import json
S='c2d924ff0f5e06a80c926ebe00d521e207cc39fe';RAW=f'https://raw.githubusercontent.com/virtualchickenfr/chickensmp/{S}/';d="/plugins/ChickenSMPPackHost";B='bak-2026-12-23'
o=[]
for j in ['GuiClean','Dungeons','Nick','Extras']:
    n=f'ChickenSMP{j}.jar'; o+=[{"rename":{"root":"/plugins","from":n,"to":n+"."+B}},{"pull":{"url":RAW+n,"dir":"/plugins","name":n}},{"sha":"/plugins/"+n}]
o+=[{"rename":{"root":"/plugins","from":"ChickenSMPKillEffects-4.4.0.jar","to":"ChickenSMPKillEffects-4.4.0.jar.disabled"}},{"pull":{"url":RAW+"ChickenSMPKillEffects-5.0.0.jar","dir":"/plugins","name":"ChickenSMPKillEffects-5.0.0.jar"}},{"sha":"/plugins/ChickenSMPKillEffects-5.0.0.jar"},{"copy":{"path":"/plugins/ChickenSMPKillEffects/killeffects.db","to":"killeffects.db."+B}},
 {"copy":{"path":"/plugins/ChickenSMPDungeons/config.yml","to":"config.yml."+B}},{"replace":"/plugins/ChickenSMPDungeons/config.yml","from":"^  ability-damage: 1\\.0$","to":"  ability-damage: 1.5"},
 {"rename":{"root":d,"from":"pack.zip","to":"pack.zip."+B}},{"pull":{"url":RAW+"pack-2026-12-23b.zip","dir":d,"name":"pack.zip"}},{"sha":d+"/pack.zip"},{"cmd":"packhost apply"},{"cmd":"list"}]
print(json.dumps(o))
