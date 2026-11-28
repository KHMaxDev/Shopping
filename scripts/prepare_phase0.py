"""Genera matriz fiel al PDF y wireframes estáticos de planeación."""
from pathlib import Path
import re
import html
import pymupdf

ROOT = Path(__file__).resolve().parents[1]
SOURCE = Path(r'C:\Users\madox\Downloads\Plan_de_Accion_Aplicacion_Compras.pdf')
doc = pymupdf.open(SOURCE)
text = '\n'.join(doc[i].get_text() for i in (3, 4, 5))
rows = re.findall(r'(RF-\d+)\s+(.+?)\s+(P[123])', text, re.S)
assert len(rows) == 70
assert len({r[0] for r in rows}) == 70
groups = [
    (range(1,4), '1', 'CA-01'), (range(4,5), '2', 'CA-13,14'),
    (range(5,6), '1', 'CA-15'), (range(10,11), '2', 'CA-02,03'),
    (range(11,15), '3', 'CA-04,05'), (range(15,18), '2', 'CA-02,07'),
    (range(18,19), '3', 'CA-06'), (range(22,26), '4', 'CA-09'),
    (range(26,28), '4', 'CA-10'), (range(34,39), '2', 'CA-08'),
    (range(42,47), '4', 'CA-11'), (range(47,48), '4', 'CA-12'),
    (range(62,67), '2', 'CA-13,14')]
out = ['# Matriz de requerimientos\n',
       'Línea base propuesta, 2026-11-27. Los 70 RF conservan identificador, texto y prioridad del PDF (pp. 4-6). P1 entra al MVP; P2/P3 queda fuera. Las fases y escenarios CA son asignaciones de esta planeación. RF-01, RF-02, RF-03 y RF-05 se implementan en fase 1; consultar `15-FASE-01.md` para validación y límites. Los demás RF permanecen pendientes.\n',
       '| ID | Requerimiento del plan | Prioridad | Fase | Aceptación |',
       '|---|---|---|---|---|']
for ident, desc, priority in rows:
    n = int(ident[3:])
    match = next(((p, ca) for nums, p, ca in groups if n in nums), None)
    assert priority != 'P1' or match
    phase, ca = match if match else ('Posterior', 'Fuera del MVP')
    out.append(f'| {ident} | {" ".join(desc.split())} | {priority} | {phase} | {ca} |')
out += ['\n## Requerimientos no funcionales\n',
        'RNF-01..03: inicio <3 s, descarga <50 MB y consultas <500 ms como objetivos medibles, no resultados. RNF-04..06: offline, TalkBack/fuentes escalables y acciones principales en <=3 interacciones. RNF-07..09: HTTPS al integrar red, privacidad local e integridad. RNF-10..13: extensibilidad, capas, API 26 propuesta y eficiencia energética. RNF-14: respaldo/restauración pospuesto por conflicto con alcance MVP. RNF-15..17: recursos traducibles, procedencia de precios y tolerancia a fallos externos.\n',
        'Ver `12-TESTING.md` para método, escenarios y métricas; `14-DECISIONS.md` para supuestos. RF-05 comprende tamaño y familia de fuente, no solo tamaño. RF-43 contempla revisión de listas fotografiadas; el reconocimiento manuscrito requiere evaluación específica.']
(ROOT/'docs/02-REQUIREMENTS.md').write_text('\n'.join(out)+'\n', encoding='utf-8')

P = ROOT/'docs/prototypes'
P.mkdir(parents=True, exist_ok=True)
svg = ['<svg xmlns="http://www.w3.org/2000/svg" width="1232" height="1620" viewBox="0 0 1232 1620">',
       '<rect width="1232" height="1620" fill="#E8EEE8"/>']
def txt(x,y,s,size=17,color='#182D25',weight='normal'):
    svg.append(f'<text x="{x}" y="{y}" font-family="Arial, sans-serif" font-size="{size}" font-weight="{weight}" fill="{color}">{html.escape(s)}</text>')
def rect(x,y,w,h,fill='#FFFFFF',stroke='none',r=16):
    svg.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}" stroke="{stroke}"/>')
txt(40,48,'MIS COMPRAS / FASE 0',16,'#205642','bold')
txt(40,90,'Una compra clara. Un gasto bajo control.',32,weight='bold')
txt(40,124,'Wireframes de Android · Todos los datos son simulados · No es una aplicación funcional',17)
def screen(col,row,num,title,sub):
    x=40+col*400; y=168+row*704
    rect(x,y,376,664,'#F5F7F3','#A6B6AC',24)
    txt(x+24,y+32,'MIS COMPRAS',13,'#205642','bold')
    txt(x+24,y+76,title,26,weight='bold')
    txt(x+24,y+106,sub,15,'#4C6258')
    rect(x+16,y+592,344,52,'#FFFFFF')
    for i,label in enumerate(['Inicio','Precios','Listas','Gastos','Perfil']):
        txt(x+24+i*68,y+624,label,13,'#205642')
    txt(x+4,y+690,f'{num:02d} / {title}',15,'#4C6258')
    return x,y
def card(x,y,label,value,detail=None):
    rect(x+24,y,328,110)
    txt(x+40,y+28,label,15,'#4C6258')
    txt(x+40,y+64,value,28,weight='bold')
    if detail: txt(x+40,y+91,detail,14,'#4C6258')
def button(x,y,label,primary=True):
    rect(x+24,y,328,52,'#205642' if primary else '#E0EADD')
    txt(x+40,y+33,label,17,'#FFFFFF' if primary else '#205642','bold')
def field(x,y,label,value):
    txt(x+24,y,label,14,'#4C6258')
    rect(x+24,y+10,328,48,'#FFFFFF','#71877A',8)
    txt(x+40,y+40,value,17)
x,y=screen(0,0,1,'Empieza con una compra','Sin cuenta. Tus datos en este dispositivo.')
card(x,y+132,'Gastos de hoy','$0.00','Todavía no registras compras.')
button(x,y+262,'Registrar compra')
button(x,y+326,'Escanear ticket',False)
button(x,y+390,'Importar fotografía',False)
txt(x+24,y+480,'Tu historial empieza contigo.',18,weight='bold')
txt(x+24,y+510,'Configura tu presupuesto en Perfil.',16)
x,y=screen(1,0,2,'Registrar compra','Captura manual · Campos obligatorios')
field(x,y+142,'Establecimiento','Tienda de ejemplo · Centro')
field(x,y+224,'Fecha de compra','27/11/2026')
field(x,y+306,'Importe total (MXN)','135.50')
button(x,y+386,'Agregar productos',False)
txt(x+24,y+470,'Sin desglose: gasto sin clasificar.',15)
button(x,y+508,'Revisar compra')
x,y=screen(2,0,3,'Revisar ticket','Borrador · Aún no se registra como gasto')
field(x,y+142,'Establecimiento · Corregir','Supermercado de ejemplo')
field(x,y+222,'Fecha · Corregir','27/11/2026')
rect(x+24,y+302,328,112)
txt(x+40,y+332,'Leche 1 L · 1 pieza',17)
txt(x+40,y+360,'$28.00 · Editar producto',17)
txt(x+40,y+390,'Otras 3 partidas: $107.50',16)
txt(x+24,y+454,'Total revisado: $135.50',23,weight='bold')
button(x,y+478,'Confirmar y guardar')
txt(x+24,y+557,'Cancelar y volver sin guardar',16,'#205642')
x,y=screen(0,1,4,'Comparar precios','Arroz blanco · Presentaciones equivalentes')
card(x,y+132,'Tienda A · 1 kg','$28.00 / kg','Presentación: $28.00')
txt(x+24,y+266,'Ticket · 27 nov 2026 · Reciente',15)
card(x,y+294,'Tienda B · 500 g','$32.00 / kg','Presentación: $16.00')
txt(x+24,y+428,'Ticket · 25 nov 2026 · Referencia',15)
rect(x+24,y+458,328,100,'#FFF0CC')
txt(x+40,y+490,'Son precios observados.',18,'#704B00','bold')
txt(x+40,y+518,'El precio y la disponibilidad',16,'#704B00')
txt(x+40,y+542,'pueden cambiar.',16,'#704B00')
x,y=screen(1,1,5,'Lista de la semana','3 productos · Ninguno comprado')
for i,(name,price) in enumerate([('Arroz · 1 kg','$28.00'),('Leche · 1 L','$28.00'),('Manzanas · 1 kg','Sin precio')]):
    yy=y+140+i*88
    rect(x+24,yy,328,72)
    rect(x+40,yy+24,24,24,'#FFFFFF','#4C6258',4)
    txt(x+80,yy+29,name,17)
    txt(x+80,yy+55,price,15,'#4C6258')
txt(x+24,y+436,'Subtotal conocido: $56.00',22,weight='bold')
txt(x+24,y+466,'2 de 3 productos tienen precio.',16)
button(x,y+496,'Agregar producto',False)
x,y=screen(2,1,6,'Gastos y presupuesto','Semana del 23 al 29 de noviembre')
card(x,y+132,'Gasto confirmado','$345.50','Presupuesto semanal: $1,500.00')
card(x,y+264,'Disponible','$1,154.50','Las listas no cuentan como gasto.')
button(x,y+398,'Ver historial de compras',False)
button(x,y+464,'Editar presupuesto',False)
txt(x+24,y+558,'Por tienda · Por categoría',16,'#205642')
txt(40,1592,'Propuesta para revisión · El prototipo no valida OCR, persistencia ni accesibilidad en dispositivo.',16,'#4C6258')
svg.append('</svg>')
(P/'pantallas.svg').write_text('\n'.join(svg),encoding='utf-8')
vector=pymupdf.open(P/'pantallas.svg')
pdf=pymupdf.open('pdf',vector.convert_to_pdf())
pdf[0].get_pixmap().save(P/'pantallas.png')
print(f'Requerimientos: {len(rows)}; P1: {sum(r[2]=="P1" for r in rows)}. Wireframes: 6.')
