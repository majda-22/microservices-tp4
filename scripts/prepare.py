from pathlib import Path
import secrets,json,os
root=Path(__file__).resolve().parents[1]
if not (root/'.env').exists():
 (root/'.env').write_text('POSTGRES_PASSWORD='+secrets.token_hex(24)+'\nPGADMIN_PASSWORD='+secrets.token_hex(24)+'\n')
 os.chmod(root/'.env',0o600)
(root/'.runtime').mkdir(exist_ok=True)
(root/'.runtime/servers.json').write_text(json.dumps({'Servers':{'1':{'Name':'CQRS — Majda Ait Lamouden','Group':'TP4','Host':'postgres','Port':5432,'MaintenanceDB':'cqrs','Username':'majda','SSLMode':'prefer'}}},ensure_ascii=False,indent=2))
print('Configuration locale prête ; paramètres privés conservés dans .env.')
