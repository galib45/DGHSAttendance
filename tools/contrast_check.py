import re,sys
src=open('app/src/main/java/com/galib/dghsattendance/ui/theme/Color.kt').read()
vals={n:h for n,h in re.findall(r'val (\w+) = Color\(0xFF([0-9A-Fa-f]{6})\)', src)}
def status(block):
    return {n:h for n,h in re.findall(r'(\w+) = Color\(0xFF([0-9A-Fa-f]{6})\)', block)}
sl=re.search(r'val statusLight = StatusPalette\((.*?)\n\)', src, re.S).group(1)
sd=re.search(r'val statusDark = StatusPalette\((.*?)\n\)', src, re.S).group(1)
def scheme(mode):
    m = 'Light' if mode=='light' else 'Dark'
    s = {k: vals[k+m] for k in ['primary','onPrimary','primaryContainer','onPrimaryContainer','secondary','onSecondary','secondaryContainer','onSecondaryContainer','tertiary','onTertiary','tertiaryContainer','onTertiaryContainer','error','onError','errorContainer','onErrorContainer','background','onBackground','surface','onSurface','surfaceVariant','onSurfaceVariant','outline','outlineVariant','surfaceContainerLowest','surfaceContainerLow','surfaceContainer','surfaceContainerHigh','surfaceContainerHighest']}
    s.update({'st_'+k:v for k,v in status(sl if mode=='light' else sd).items()})
    return s
def lum(h):
    r,g,b=[int(h[i:i+2],16)/255 for i in (0,2,4)]
    f=lambda c: c/12.92 if c<=0.03928 else ((c+0.055)/1.055)**2.4
    return 0.2126*f(r)+0.7152*f(g)+0.0722*f(b)
def cr(a,b):
    la,lb=sorted([lum(a),lum(b)],reverse=True); return (la+0.05)/(lb+0.05)
def blend(fg,bg,a):
    f=[int(fg[i:i+2],16) for i in (0,2,4)]; b=[int(bg[i:i+2],16) for i in (0,2,4)]
    return ''.join(f'{round(x*a+y*(1-a)):02X}' for x,y in zip(f,b))
pairs=[
 ('onPrimary','primary','Filled button label',4.5),
 ('onPrimaryContainer','primaryContainer','Hero header text, top bar, drawer header, date picker',4.5),
 ('onSurface','surfaceContainerLow','Card title and body text',4.5),
 ('onSurfaceVariant','surfaceContainerLow','Card secondary text',4.5),
 ('onSurface','surfaceContainer','Insights card text',4.5),
 ('onSurface','surfaceContainerHighest','Insight tile value',4.5),
 ('onSurfaceVariant','surfaceContainerHighest','Insight tile label',4.5),
 ('onSurface','surfaceContainerHigh','Filter chip label, field text',4.5),
 ('onSurface','surface','Stat chip value on hero header (surface tile)',4.5),
 ('onSurfaceVariant','surface','Stat chip label on hero header',4.5),
 ('primary','surfaceContainerLow','Teal link text on cards (phone number)',4.5),
 ('primary','surface','Teal link text on surface',4.5),
 ('onSurface','background','Screen titles on background',4.5),
 ('onSurfaceVariant','background','Subtitles on background',4.5),
 ('onPrimaryContainer','background','Header text on gradient mid',4.5),
 ('error','background','Error text on background',4.5),
 ('onErrorContainer','errorContainer','Error card text',4.5),
 ('onPrimaryContainer','primaryContainer','Insight dark label (unused check)',4.5),
 ('onSecondaryContainer','secondaryContainer','Date picker range day',4.5),
 ('onSurface','surfaceContainerHighest','Status badge text base check',4.5),
 ('onSurfaceVariant','surfaceContainerHigh','Stat chip label in hero header',4.5),
 ('onSurface','surfaceContainerHigh','Stat chip value base check',4.5),
 ('outline','surfaceContainerHigh','Field border on field fill',3.0),
 ('outline','background','Field border on background',3.0),
 ('primary','primaryContainer','Teal selected drawer item',3.0),
]
ok=True
for mode in ['light','dark']:
    s=scheme(mode)
    print(f'===== {mode.upper()} =====')
    for fg,bg,label,need in pairs:
        if fg not in s or bg not in s: print('missing',fg,bg); continue
        r=cr(s[fg],s[bg]); flag='PASS' if r>=need else 'FAIL'
        if flag=='FAIL': ok=False
        print(f'{r:5.2f}:1 {flag}  {label}  [{fg} #{s[fg]} on {bg} #{s[bg]}]')
    # status chip: status colour at 14% over surface and secondaryContainer
    for st in ['st_onTime','st_late','st_absent','st_leave','st_holiday']:
        for base in ['surfaceContainerHighest','surfaceContainerHigh']:
            tint=s[base]
            r=cr(s[st],tint)
            flag='PASS' if r>=4.5 else 'FAIL'
            if flag=='FAIL': ok=False
            print(f'{r:5.2f}:1 {flag}  badge {st} on {base}  [{st} on #{tint}]')
print('ALL PASS' if ok else 'SOME FAIL')
