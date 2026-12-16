"""Prepare the source tree for one Minecraft version: python3 versions/apply.py 1.20.1
The checked-in code targets 1.21.1; other versions get small patches. Run on a clean checkout."""
import sys, re
V = {
  #          yarn               fabric api        java
  '1.20.1': ('1.20.1+build.10', '0.92.2+1.20.1',  17),
  '1.20.4': ('1.20.4+build.3',  '0.97.2+1.20.4',  17),
  '1.21.1': ('1.21.1+build.3',  '0.116.0+1.21.1', 21),
  '1.21.4': ('1.21.4+build.8',  '0.119.2+1.21.4', 21),
}
mc = sys.argv[1]
yarn, api, java = V[mc]
def sub(path, old, new):
    s = open(path).read()
    assert s.count(old) == 1, (mc, path, old)
    open(path, 'w').write(s.replace(old, new))
p = 'gradle.properties'
s = open(p).read()
for k, v in {'minecraft_version': mc, 'yarn_mappings': yarn, 'fabric_version': api}.items():
    s = re.sub(rf'(?m)^{k}=.*$', f'{k}={v}', s)
open(p, 'w').write(s)
m = 'src/main/resources/fabric.mod.json'
sub(m, '"minecraft": "1.21.1"', f'"minecraft": "{mc}"')
sub(m, '"java": ">=21"', f'"java": ">={java}"')
if java == 17:
    b = 'build.gradle'
    t = open(b).read()
    open(b, 'w').write(t.replace('options.release = 21', 'options.release = 17').replace('VERSION_21', 'VERSION_17'))
    sub('src/main/resources/vibeclient.mixins.json', 'JAVA_21', 'JAVA_17')
F = 'src/main/java/dev/vibe/client/fabric/'
if mc == '1.20.1':
    sub(F + 'SelfTest.java', 'WorldPresets::createDemoOptions, mc.currentScreen);', 'WorldPresets::createDemoOptions);')
if mc == '1.20.1':
    sub(F + 'ModMenuScreen.java', 'mouseScrolled(double mx, double my, double horizontal, double vertical)', 'mouseScrolled(double mx, double my, double vertical)')
if mc == '1.21.4':
    sub(F + 'SelfTest.java', 'new GameRules()', 'new GameRules(net.minecraft.resource.featuretoggle.FeatureFlags.DEFAULT_ENABLED_FEATURES)')
    x = F + 'mixin/GameRendererMixin.java'
    sub(x, 'CallbackInfoReturnable<Double>', 'CallbackInfoReturnable<Float>')
    sub(x, 'Zoom.apply(cir.getReturnValue())', '(float) Zoom.apply(cir.getReturnValue())')
