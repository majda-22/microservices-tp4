"""Vérifie les commandes, projections, événements, replay et mises à jour SSE."""
from httpcheck import *
import threading,argparse
args=argparse.ArgumentParser();args.add_argument('--mode',choices=['memory','axon'],default='axon');mode=args.parse_args().mode
ROOT=Path(__file__).resolve().parent;base='http://localhost:8484'
wait_json(base+'/actuator/health',timeout=180)
s,created=request(base+'/commands/accounts','POST',{'initialBalance':1000,'currency':'MAD'});check('Account command accepted',s==202,created);id=created['id']
s,statement=wait_json(base+'/query/accounts/'+id,lambda s,b:s==200 and b['account']['status']=='ACTIVATED');check('Created account projected and activated',statement['account']['balance']==1000)
s,all_accounts=request(base+'/query/accounts');check('Typed account list crosses QueryGateway',s==200 and any(a['id']==id for a in all_accounts))
s,_=request(base+'/commands/accounts/'+id+'/credit','POST',{'amount':250});check('Credit command accepted',s==202)
s,_=request(base+'/commands/accounts/'+id+'/debit','POST',{'amount':100});check('Debit command accepted',s==202)
s,statement=wait_json(base+'/query/accounts/'+id,lambda s,b:s==200 and b['account']['balance']==1150 and len(b['operations'])==2);check('Credit and debit projected with exact balance',True,statement)
s,events=request(base+'/query/accounts/'+id+'/events');check('Event Store contains ordered creation activation and operations',s==200 and [e['sequence'] for e in events]==[0,1,2,3] and len(events)==4)
s,_=request(base+'/commands/accounts/'+id+'/debit','POST',{'amount':999999});check('Overdraft rejected',s==422)
s,after=request(base+'/query/accounts/'+id+'/events');check('Rejected command persists no event',len(after)==4)
s,_=request(base+'/commands/accounts/'+id+'/status','PUT',{'status':'SUSPENDED'});check('Suspension command accepted',s==202)
wait_json(base+'/query/accounts/'+id,lambda s,b:s==200 and b['account']['status']=='SUSPENDED')
s,_=request(base+'/commands/accounts/'+id+'/credit','POST',{'amount':1});check('Suspended account rejects credit',s==422)
s,_=request(base+'/commands/accounts/'+id+'/status','PUT',{'status':'ACTIVATED'});check('Reactivation accepted',s==202)
wait_json(base+'/query/accounts/'+id,lambda s,b:s==200 and b['account']['status']=='ACTIVATED')
old_ids={o['id'] for o in statement['operations']};opened=threading.Event();received=threading.Event();updates=[];failures=[]
def subscribe():
 try:
  with urllib.request.urlopen(base+'/query/accounts/'+id+'/watch',timeout=20) as response:
   opened.set()
   for raw in response:
    if not raw.startswith(b'data:'):continue
    event=json.loads(raw.decode()[5:].strip())
    if event['id'] not in old_ids and event['type']=='CREDIT' and event['amount']==25:
     updates.append(event);received.set();return
 except Exception as error:failures.append(str(error));opened.set()
thread=threading.Thread(target=subscribe,daemon=True);thread.start();assert opened.wait(15),'Subscription did not open';assert not failures,failures
s,_=request(base+'/commands/accounts/'+id+'/credit','POST',{'amount':25});check('Credit while SSE subscription is open',s==202)
check('QueryUpdateEmitter delivers a new operation through SSE',received.wait(20),updates or failures)
s,statement=wait_json(base+'/query/accounts/'+id,lambda s,b:s==200 and b['account']['balance']==1175 and len(b['operations'])==3)
s,b=request(base+'/query/accounts/replay','POST',{});check('Projection reset and replay accepted',s==202,b)
s,rebuilt=wait_json(base+'/query/accounts/'+id,lambda s,b:s==200 and b['account']['balance']==1175 and len(b['operations'])==3,timeout=120)
check('Replay reconstructs balance and operation history',True,rebuilt)
s,events=request(base+'/query/accounts/'+id+'/events');check('Replay leaves seven source events unchanged',s==200 and len(events)==7)
s,_=request(base+'/query/accounts/missing-account');check('Missing account returns 404',s==404)
s,_=request(base+'/commands/accounts/'+id+'/credit','POST',{'amount':0});check('Nonpositive amount rejected at API boundary',s==400)
s,doc=request(base+'/v3/api-docs');check('OpenAPI exposes command and query sides',s==200 and '/commands/accounts' in doc['paths'] and '/query/accounts/{id}' in doc['paths'])
(ROOT/(mode+'-account.json')).write_text(json.dumps({'id':id,'profile':mode,'balance':rebuilt['account']['balance']},indent=2)+'\n')
(ROOT/(mode+'-events.json')).write_text(json.dumps(events,ensure_ascii=False,indent=2)+'\n')
save(ROOT/(mode+'-results.json'))
