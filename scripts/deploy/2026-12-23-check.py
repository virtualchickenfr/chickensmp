import json
d="/plugins/ChickenSMPPackHost"
o=[{"sha":d+"/pack.zip"},{"sha":"/plugins/ChickenSMPDungeons.jar"},{"sha":"/plugins/ChickenSMPNick.jar"},{"sha":"/plugins/ChickenSMPExtras.jar"},{"sha":"/plugins/ChickenSMPGuiClean.jar"},{"sha":"/plugins/ChickenSMPKillEffects-4.4.0.jar"},{"read":"/plugins/ChickenSMPDungeons/config.yml","grep":"ability-damage"},{"ls":"/plugins/ChickenSMPExtras"},{"ls":"/plugins/ChickenSMPKillEffects"},{"ls":"/plugins"},{"cmd":"list"}]
print(json.dumps(o))
