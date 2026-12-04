"""Local vector PDF renderer using installed Cairo, Pango and librsvg via ctypes.

No network, browser process, Python package installation or elevated access is required.
Text is shaped by Pango; SVG diagrams remain vector graphics.
"""
from ctypes import CDLL, POINTER, Structure, byref, c_char_p, c_double, c_int, c_void_p
from ctypes.util import find_library
from html.parser import HTMLParser
from pathlib import Path
import re
import xml.etree.ElementTree as ET


def load(name):
    path=find_library(name)
    if not path: raise RuntimeError('Missing system library: '+name)
    return CDLL(path)


def function(lib, name, result, *args):
    method=getattr(lib, name)
    method.restype=result
    method.argtypes=list(args)
    return method


CAIRO=load('cairo'); PANGO=load('pango-1.0'); PC=load('pangocairo-1.0'); RSVG=load('rsvg-2'); GOBJECT=load('gobject-2.0')
pdf_create=function(CAIRO,'cairo_pdf_surface_create',c_void_p,c_char_p,c_double,c_double)
pdf_resize=function(CAIRO,'cairo_pdf_surface_set_size',None,c_void_p,c_double,c_double)
pdf_metadata=function(CAIRO,'cairo_pdf_surface_set_metadata',None,c_void_p,c_int,c_char_p)
create=function(CAIRO,'cairo_create',c_void_p,c_void_p)
destroy=function(CAIRO,'cairo_destroy',None,c_void_p)
finish=function(CAIRO,'cairo_surface_finish',None,c_void_p)
surface_destroy=function(CAIRO,'cairo_surface_destroy',None,c_void_p)
status=function(CAIRO,'cairo_surface_status',c_int,c_void_p)
status_text=function(CAIRO,'cairo_status_to_string',c_char_p,c_int)
show_page=function(CAIRO,'cairo_show_page',None,c_void_p)
move=function(CAIRO,'cairo_move_to',None,c_void_p,c_double,c_double)
color=function(CAIRO,'cairo_set_source_rgb',None,c_void_p,c_double,c_double,c_double)
rectangle=function(CAIRO,'cairo_rectangle',None,c_void_p,c_double,c_double,c_double,c_double)
fill=function(CAIRO,'cairo_fill',None,c_void_p)
save=function(CAIRO,'cairo_save',None,c_void_p)
restore=function(CAIRO,'cairo_restore',None,c_void_p)
translate=function(CAIRO,'cairo_translate',None,c_void_p,c_double,c_double)
new_layout=function(PC,'pango_cairo_create_layout',c_void_p,c_void_p)
show_layout=function(PC,'pango_cairo_show_layout',None,c_void_p,c_void_p)
layout_context=function(PANGO,'pango_layout_get_context',c_void_p,c_void_p)
resolution=function(PC,'pango_cairo_context_set_resolution',None,c_void_p,c_double)
base_dir=function(PANGO,'pango_context_set_base_dir',None,c_void_p,c_int)
layout_auto=function(PANGO,'pango_layout_set_auto_dir',None,c_void_p,c_int)
layout_width=function(PANGO,'pango_layout_set_width',None,c_void_p,c_int)
layout_wrap=function(PANGO,'pango_layout_set_wrap',None,c_void_p,c_int)
layout_alignment=function(PANGO,'pango_layout_set_alignment',None,c_void_p,c_int)
layout_spacing=function(PANGO,'pango_layout_set_spacing',None,c_void_p,c_int)
layout_text=function(PANGO,'pango_layout_set_text',None,c_void_p,c_char_p,c_int)
font_desc=function(PANGO,'pango_font_description_from_string',c_void_p,c_char_p)
set_font=function(PANGO,'pango_layout_set_font_description',None,c_void_p,c_void_p)
free_font=function(PANGO,'pango_font_description_free',None,c_void_p)
layout_size=function(PANGO,'pango_layout_get_size',None,c_void_p,POINTER(c_int),POINTER(c_int))
unref=function(GOBJECT,'g_object_unref',None,c_void_p)
rsvg_new=function(RSVG,'rsvg_handle_new_from_file',c_void_p,c_char_p,POINTER(c_void_p))


class Rect(Structure):
    _fields_=[('x',c_double),('y',c_double),('width',c_double),('height',c_double)]


rsvg_render=function(RSVG,'rsvg_handle_render_document',c_int,c_void_p,c_void_p,POINTER(Rect),POINTER(c_void_p))


class Node:
    def __init__(self,tag='',attrs=None): self.tag=tag;self.attrs=dict(attrs or []);self.children=[]
    def text(self):
        return ''.join(child.text() if isinstance(child,Node) else child for child in self.children).strip()
    def descendants(self,tag):
        result=[]
        for child in self.children:
            if isinstance(child,Node):
                if child.tag==tag: result.append(child)
                result.extend(child.descendants(tag))
        return result


class Fragment(HTMLParser):
    def __init__(self,text):
        super().__init__(convert_charrefs=True);self.root=Node();self.stack=[self.root];self.feed(text)
    def handle_starttag(self,tag,attrs):
        child=Node(tag,attrs);self.stack[-1].children.append(child)
        if tag not in {'img','br','hr','meta','link','input'}:self.stack.append(child)
        if tag=='br':self.stack[-1].children.append('\n')
    def handle_endtag(self,tag):
        for i in range(len(self.stack)-1,0,-1):
            if self.stack[i].tag==tag:
                self.stack=self.stack[:i];return
    def handle_data(self,data): self.stack[-1].children.append(data)


class Renderer:
    def __init__(self,destination):
        self.surface=pdf_create(str(destination).encode(),842,595)
        pdf_metadata(self.surface,0,b'Software Design Phase 2 - Domain Store')
        pdf_metadata(self.surface,1,'متین محمدی؛ پوریا ارجمندی'.encode())
        pdf_metadata(self.surface,4,b'Local Cairo/Pango/librsvg design report builder')
        self.cr=create(self.surface)
        self.audit=[]
    def box(self,x,y,w,h,shade=(.93,.96,.97)):
        color(self.cr,*shade);rectangle(self.cr,x,y,w,h);fill(self.cr)
    def text(self,text,x,y,w,size=11,rtl=True,bold=False,draw=True,ink=(.12,.21,.28),mono=False):
        layout=new_layout(self.cr)
        context=layout_context(layout);resolution(context,72);base_dir(context,1 if rtl else 0)
        layout_auto(layout,0);layout_width(layout,int(w*1024));layout_wrap(layout,2)
        layout_alignment(layout,2 if rtl else 0);layout_spacing(layout,int(size*.18*1024))
        font=font_desc((('DejaVu Sans Mono' if mono else 'Vazirmatn')+(' Bold' if bold else '')+' '+str(size)).encode())
        set_font(layout,font);free_font(font)
        encoded=text.encode();layout_text(layout,encoded,len(encoded))
        width=c_int();height=c_int();layout_size(layout,byref(width),byref(height))
        result=height.value/1024
        if draw:
            color(self.cr,*ink);move(self.cr,x,y);show_layout(self.cr,layout)
        unref(layout)
        return result
    def table(self,node,x,y,w,size,draw):
        rows=node.descendants('tr');cols=max(len([c for c in r.children if isinstance(c,Node) and c.tag in {'td','th'}]) for r in rows)
        weights=[.27,.73] if cols==2 else ([.24,.17,.17,.42] if cols==4 and len(rows)==3 else [1/cols]*cols)
        for index,row in enumerate(rows):
            cells=[c for c in row.children if isinstance(c,Node) and c.tag in {'td','th'}]
            heights=[self.text(c.text(),0,0,w*weights[i]-14,size,draw=False,bold=index==0) for i,c in enumerate(cells)]
            h=max(heights)+11
            if draw:
                self.box(x,y,w,h,(.91,.95,.97) if index==0 else ((.97,.98,.99) if index%2==0 else (1,1,1)))
                cursor=x+w
                for i,cell in enumerate(cells):
                    cw=w*weights[i];cursor-=cw
                    self.text(cell.text(),cursor+7,y+5,cw-14,size,bold=index==0)
            y+=h
        return y+7
    def content(self,node,x,y,w,size,draw=True):
        for child in node.children:
            if not isinstance(child,Node):continue
            if child.tag=='table':y=self.table(child,x,y,w,size-1,draw)
            elif child.tag=='pre':
                h=self.text(child.text(),0,0,w-20,size-1,rtl=False,mono=True,draw=False)+18
                if draw:
                    self.box(x,y,w,h);self.text(child.text(),x+10,y+9,w-20,size-1,rtl=False,mono=True)
                y+=h+7
            elif child.tag in {'p','h2'}:
                fs=size+3 if child.tag=='h2' else size
                rtl=child.attrs.get('dir')!='ltr'
                h=self.text(child.text(),x,y,w,fs,rtl=rtl,bold=child.tag=='h2',draw=draw)
                y+=h+9
            elif child.tag=='div':
                if child.attrs.get('class') in {'callout','eyebrow'}:
                    h=self.text(child.text(),0,0,w-20,size,draw=False)+16
                    if draw:
                        self.box(x,y,w,h);self.text(child.text(),x+10,y+8,w-20,size,bold=child.attrs.get('class')=='eyebrow')
                    y+=h+9
                else:y=self.content(child,x,y,w,size,draw)
        return y
    def graphic(self,path,x,y,w,h):
        error=c_void_p();handle=rsvg_new(str(path).encode(),byref(error))
        if not handle:raise RuntimeError('Cannot open SVG '+str(path))
        attributes=ET.parse(path).getroot().attrib
        sw=float(re.sub('[^0-9.]','',attributes['width']))
        sh=float(re.sub('[^0-9.]','',attributes['height']))
        scale=min(w/sw,h/sh)
        rendered_width=sw*scale;rendered_height=sh*scale
        # PlantUML sets preserveAspectRatio=none. Match the viewport to the
        # original aspect ratio so neither geometry nor glyphs are distorted.
        rect=Rect(x+(w-rendered_width)/2,y+(h-rendered_height)/2,rendered_width,rendered_height)
        if not rsvg_render(handle,self.cr,byref(rect),byref(error)):
            raise RuntimeError('Cannot render SVG '+str(path))
        unref(handle)
    def page(self,record,index,revision):
        root=Fragment(record['content']).root
        images=root.descendants('img')
        w,h=841.89,595.28
        figure=None
        if images:
            figure=Path(__file__).parent/images[0].attrs['src']
            attrs=ET.parse(figure).getroot().attrib
            sw=float(re.sub('[^0-9.]','',attrs['width']));sh=float(re.sub('[^0-9.]','',attrs['height']))
            candidates=[(841.89,595.28),(595.28,841.89),(1190.55,841.89),(841.89,1190.55),(1683.78,1190.55)]
            for pw,ph in candidates:
                scale=min((pw-96)/sw,(ph-160)/sh)
                if scale*14>=8.5:
                    w,h=pw,ph;break
            else:w,h=candidates[-1]
        pdf_resize(self.surface,w,h)
        self.box(0,0,w,h,(1,1,1))
        self.text('SOFTWARE DESIGN / PHASE 02',48,22,w-96,8,rtl=False,ink=(.32,.44,.49))
        self.text('DOMAIN STORE',48,22,w-96,8,rtl=True,ink=(.32,.44,.49))
        self.box(48,38,w-96,1,(.7,.8,.84))
        y=49+self.text(record['title'],48,49,w-96,22,bold=True)
        if record['subtitle']:
            y+=self.text(record['subtitle'],48,y+4,w-96,8.5,rtl=False,mono=True)+8
        else:y+=10
        footer_y=h-29
        if figure:
            captions=[node for node in root.children if isinstance(node,Node) and node.tag=='p']
            caption_height=sum(self.text(n.text(),0,0,w-96,9 if n.attrs.get('class')=='source' else 10,rtl=n.attrs.get('class')!='source',draw=False)+6 for n in captions)
            fh=footer_y-13-y-caption_height
            self.graphic(figure,48,y,w-96,fh)
            main_text_pt=min((w-96)/sw,fh/sh)*14
            y+=fh+5
            for n in captions:
                is_source=n.attrs.get('class')=='source'
                y+=self.text(n.text(),48,y,w-96,9 if is_source else 10,rtl=not is_source)+6
            self.audit.append({'page':index,'title':record['title'],'diagram':figure.name,'diagramMainTextApproxPt':round(main_text_pt,1),'widthPt':w,'heightPt':h})
        else:
            for size in [11.5,11,10.5,10]:
                end=self.content(root,48,y,w-96,size,draw=False)
                if end<=footer_y-12:break
            else:raise RuntimeError('Content overflows page '+str(index)+': '+record['title'])
            y=self.content(root,48,y,w-96,size)
            self.audit.append({'page':index,'title':record['title'],'bodyFontPt':size,'contentBottomPt':round(y,1),'footerTopPt':footer_y})
        if y>footer_y-3:raise RuntimeError('Content touches footer on page '+str(index))
        self.text('Code revision '+revision+' / design evidence in docs/',48,footer_y,w-96,8,rtl=False,ink=(.32,.44,.49))
        self.text(f'{index:02d}',48,footer_y,w-96,8,rtl=True,ink=(.32,.44,.49))
        show_page(self.cr)
    def close(self):
        destroy(self.cr);finish(self.surface)
        code=status(self.surface)
        if code:raise RuntimeError(status_text(code).decode())
        surface_destroy(self.surface)


def render(pages,destination,revision):
    import json
    renderer=Renderer(destination)
    try:
        for index,record in enumerate(pages,1):renderer.page(record,index,revision)
    finally:renderer.close()
    evidence=Path(__file__).parent/'evidence/pdf-layout-check.json'
    evidence.write_text(json.dumps({'pages':renderer.audit,'overflow':False},ensure_ascii=False,indent=2)+'\n')
