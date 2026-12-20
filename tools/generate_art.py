from PIL import Image,ImageDraw,ImageFont
from pathlib import Path
out=Path(__file__).resolve().parents[1] / 'app/src/main/res/drawable-xhdpi'
out.mkdir(exist_ok=True)
for banner in [False,True]:
    w,h=(1280,720) if banner else (768,768)
    im=Image.new("RGB",(w,h),"#040e35")
    d=ImageDraw.Draw(im)
    blue='#5689ff'
    x,y=(295,340) if banner else (384,365)
    r=182 if banner else 231
    d.arc((x-r,y-r,x+r,y+r),180,360,fill=blue,width=42)
    for s in [-1,1]:
        a=x+s*(r-21)
        d.rounded_rectangle((a-45,y-26,a+45,y+119),37,fill=blue)
    for i,dy in enumerate([43,94,58]):
        a=x+(i-1)*53
        d.rounded_rectangle((a-14,y+16-dy,a+14,y+16+dy),14,fill="white")
    d.rounded_rectangle((x-r+15,y+164,x+r-15,y+198),17,fill=blue)
    if banner:
        font=ImageFont.truetype('/System/Library/Fonts/Supplemental/Arial Bold.ttf',175)
        for t,yy in [('Audio',245),('Switch',428)]:
            d.text((587,yy),t,fill="white",font=font,anchor='lm')
    im.resize((w//4,h//4),Image.Resampling.LANCZOS).save(out/('banner.png' if banner else 'icon.png'))
