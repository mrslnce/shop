#!/usr/bin/env python3
"""Rebuild the phase-2 evidence and print-ready HTML using Python's standard library.

PDF rendering uses installed Cairo, Pango and librsvg (no browser or network).
Render editable diagrams first:
  java -Djava.awt.headless=true -jar /path/to/plantuml.jar -tsvg -o ../diagrams docs/uml
Build the PDF locally:
  python3 docs/build_design.py --pdf
The application build has no dependency on these documentation tools.
"""
from pathlib import Path
import argparse
import hashlib
import html
import json
import os
import re
import subprocess
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
DOCS = ROOT / 'docs'
DIAGRAMS = DOCS / 'diagrams'
EVIDENCE = DOCS / 'evidence'


def run(*args):
    return subprocess.check_output(args, cwd=ROOT, text=True).strip()


def paragraph(text):
    return '<p>' + text + '</p>'


def code(text):
    return '<code dir="ltr">' + html.escape(text) + '</code>'


def table(headers, rows):
    return '<table><thead><tr>' + ''.join('<th>'+v+'</th>' for v in headers) + '</tr></thead><tbody>' + ''.join('<tr>'+''.join('<td>'+v+'</td>' for v in row)+'</tr>' for row in rows) + '</tbody></table>'


def inventory(source_ref):
    files = []
    for name in run('git', 'ls-tree', '-r', '--name-only', source_ref, '--', 'src').splitlines():
        if not name.endswith('.java'): continue
        path = ROOT/name
        text = subprocess.check_output(['git','show',source_ref+':'+name],cwd=ROOT).decode()
        package = re.search(r'package\s+([\w.]+);', text).group(1)
        declaration = re.search(r'public\s+(?:(?:final|abstract)\s+)?(class|interface|enum|record)\s+(\w+)', text)
        files.append({
            'path': str(path.relative_to(ROOT)), 'package': package,
            'type': declaration.group(2) if declaration else None,
            'kind': declaration.group(1) if declaration else 'package-info',
            'sha256': hashlib.sha256(text.encode()).hexdigest(),
            'imports': re.findall(r'import\s+([\w.]+);', text),
            'publicOperations': [re.sub(r'\s+', ' ', m.strip()) for m in re.findall(
                r'public\s+(?:(?:static|final|abstract)\s+)?(?:[\w<>?,.\[\] ]+\s+)?\w+\([^)]*\)', text)],
        })
    return files


def build(source_ref, test_results):
    EVIDENCE.mkdir(parents=True, exist_ok=True)
    files = inventory(source_ref)
    source_commit = run('git', 'log', '-1', '--format=%h', source_ref, '--', 'src', 'tests')
    (EVIDENCE/'code-inventory.json').write_text(json.dumps({'sourceCommit': source_commit, 'files': files}, ensure_ascii=False, indent=2)+'\n')
    reports = [ET.parse(p).getroot() for p in test_results.glob('TEST-*.xml')]
    if not reports:
        raise SystemExit('Run mvn test first: no JUnit reports found.')
    validation = {'sourceCommit':source_commit, 'command':'mvn -o test', 'suites':[]}
    for report in reports:
        validation['suites'].append({key:report.attrib[key] for key in ['name','tests','failures','errors','skipped']})
    for key in ['tests','failures','errors','skipped']:
        validation[key] = sum(int(suite[key]) for suite in validation['suites'])
    if validation['failures'] or validation['errors']:
        raise SystemExit('JUnit reports contain failures or errors.')
    (EVIDENCE/'validation.json').write_text(json.dumps(validation, indent=2)+'\n')
    pages = []
    records = []
    def page(title, content, subtitle='', page_kind=''):
        records.append({'title':title, 'content':content, 'subtitle':subtitle, 'kind':page_kind})
        pages.append('<section class="page '+page_kind+'"><header><span>SOFTWARE DESIGN / PHASE 02</span><span>DOMAIN STORE</span></header><h1>'+title+'</h1>'+('<div class="subtitle">'+subtitle+'</div>' if subtitle else '')+content+f'<footer><span>Code revision {source_commit} / مراجع کد در فایل inventory</span><span>{len(pages)+1:02d}</span></footer></section>')
    def figure(name, title, caption, refs):
        path = DIAGRAMS/(name+'.svg')
        svg = path.read_text()
        if 'Syntax Error' in svg or 'An error has occured' in svg:
            raise SystemExit('Invalid diagram: '+name)
        dimensions=ET.fromstring(svg).attrib
        width=float(re.sub(r'[^0-9.]', '', dimensions['width']))
        page_kind='portrait' if name.startswith('activity-') else ('large' if width>1250 else '')
        page(title, '<div class="figure"><img src="diagrams/'+name+'.svg" alt="'+name+'"></div><p class="caption">'+caption+'</p><p class="source">'+code(refs)+'</p>', name+'.puml', page_kind)
    page('مستند طراحی فروشگاه', '<div class="cover"><div class="eyebrow">اصول طراحی نرم‌افزار / فاز دوم</div><h2 dir="ltr">Modular Monolith · Clean Architecture · Java 21</h2>'+table(['عضو گروه','شمارهٔ دانشجویی','شاخهٔ شخصی','مسئولیت اعلام‌شده'],[
        ['متین محمدی',code('40228073'),code('dev-matin'),'بک‌اند؛ سایر دامنه‌ها، به‌جز کاربران'],
        ['پوریا ارجمندی',code('40213404'),code('dev-pori'),'بک‌اند؛ بخش کاربران و حساب‌ها'],
    ])+'<p class="repo" dir="ltr"><a href="https://github.com/mrslnce/shop">github.com/mrslnce/shop</a></p><div class="callout">این مستند، طراحی کد فعلی و اصلاحات SOLID را پوشش می‌دهد. ادغام نهایی و تأیید مشارکت گروهی، به Pull Request و بازبینی واقعی عضو دیگر وابسته است.</div><p>منبع نیازمندی تحویل: Software-Design-Phase2-Project-AUT.pdf، هفت صفحه. تاریخچهٔ قبلی مخزن حفظ شده است.</p></div>')
    page('۱. معرفی سیستم و مرزهای اجرا', paragraph('فروشگاه آموزشی دارای ثبت‌نام و ورود، مدیریت آدرس، کاتالوگ محصول، سبد خرید، سفارش، پرداخت شبیه‌سازی‌شده، مدیریت موجودی و ثبت نظر و امتیاز است. برنامه با CLI اجرا می‌شود؛ همهٔ داده‌ها در حافظهٔ همان فرایند نگهداری می‌شوند.')+table(['ماژول','مالکیت داده و مسئولیت'],[
        ['accounts','کاربر، رمز هش‌شده، نشست، بازیابی، پروفایل و آدرس'],['catalog','مشخصات محصول، دسته‌بندی، قیمت و فعال‌بودن'],['inventory','موجودی غیرمنفی و گردش تغییرات'],['cart','اقلام و تعداد هر مشتری؛ قیمت از کاتالوگ خوانده می‌شود'],['ordering','سفارش و snapshot مستقل نام، قیمت و آدرس'],['payment','تلاش پرداخت، شناسهٔ تراکنش و بررسی رسید'],['feedback','نظر، امتیاز و شرط خرید پرداخت‌شده'],
    ])+paragraph('Workflowها عملیات چندماژولی را هماهنگ می‌کنند. composition root در '+code('bootstrap.Shop')+' پیاده‌سازی‌ها را به قراردادها متصل می‌کند. قرارداد Repository در domain و پیاده‌سازی آن در infrastructure است؛ DTOهای API به Entityهای داخلی وابسته نیستند.')+'<div class="callout">محدودیت اجرا: تک‌نخی، بدون دیتابیس پایدار، HTTP API، ارسال واقعی پیامک/ایمیل یا درگاه واقعی. اجرای مجدد برنامه دادهٔ قبلی را بازیابی نمی‌کند.</div>')
    page('۲. قواعد اصلی و رفتار تراکنش', table(['قاعده','رفتار پیاده‌سازی‌شده'],[
        ['قیمت و آدرس','سبد قیمت روز دارد؛ سفارش snapshot مستقل و مبلغ ثابت دارد.'],
        ['موجودی','در سبد و checkout رزرو یا کسر نمی‌شود؛ شروع و تأیید پرداخت دوباره بررسی می‌شود.'],
        ['موفقیت پرداخت','کسر موجودی، ثبت گردش، پرداخت‌شدن سفارش و موفق‌شدن تلاش، یک commit محلی دارند.'],
        ['تکرار تأیید','تلاش نهایی‌شده بدون تغییر دوباره بازگردانده می‌شود؛ سفارش دوباره تسویه نمی‌شود.'],
        ['خطای درگاه','تلاش PENDING باقی می‌ماند و تأیید دوباره قابل انجام است.'],
        ['خطای محلی','UnitOfWork از SnapshotResourceها checkpoint می‌گیرد و در RuntimeException یا Error آن‌ها را برمی‌گرداند.'],
        ['حریم خصوصی','نام نمایشی نویسنده منتشر می‌شود؛ رمز، هش، ایمیل و آدرس نویسنده در نظر عمومی نیست.'],
    ])+paragraph('MemoryStore در ذخیره‌سازی و خواندن، aggregate قابل‌تغییر را کپی می‌کند؛ بنابراین تغییر نسخهٔ خوانده‌شده بدون save روی دادهٔ ذخیره‌شده اثر ندارد. snapshotهای API نیز لیست‌های immutable دارند.')+'<div class="callout">rollback درون‌فرایندی، جایگزین تراکنش پایدار دیتابیس، کنترل همزمانی یا بازیابی پس از crash نیست. تماس با درگاه بیرون از commit محلی است.</div>')
    page('۳. بررسی و اصلاح SOLID', table(['اصل','شاهد در کد و نتیجهٔ بررسی'],[
        ['S / Single Responsibility','Product فقط مشخصات محصول را نگه می‌دارد؛ StockItem مالک موجودی است. Order چرخهٔ پرداخت خود را کنترل می‌کند و workflow هماهنگ‌کننده است. Repository، CLI و دامنه جدا هستند.'],
        ['O / Open-Closed','PaymentGateway و RecoveryChannel مرزهای قابل‌جایگزینی‌اند. افزودن adapter جدید، نیازمند تغییر منطق دامنه نیست؛ wiring در bootstrap تغییر می‌کند.'],
        ['L / Liskov Substitution','پیاده‌سازی‌های Repository رفتار Optional برای نبود شناسه، snapshot لیست و ذخیرهٔ مستقل را رعایت می‌کنند. GatewayContractTest جایگزینی درگاه و خطاهای رسید را بررسی می‌کند. این شواهد تضمین خودکار برای adapter آینده نیستند.'],
        ['I / Interface Segregation','CatalogPort، InventoryPort و OrderingPort گسترده بودند. به قراردادهای مصرف‌کننده‌محور تفکیک شدند؛ مرور محصول دیگر عملیات ساخت محصول یا پرداخت سفارش را دریافت نمی‌کند.'],
        ['D / Dependency Inversion','Use caseها به port و Repository interface وابسته‌اند. adapterها قراردادها را پیاده می‌کنند؛ Domain به infrastructure وابسته نیست.'],
    ])+paragraph('اصلاح این مرحله در commit '+code(source_commit)+' ثبت شده است. عملیات و رفتارهای قبلی حفظ شده‌اند. تفکیک interfaceها جایگزین مرز اعتماد نیست؛ APIهای داخلیِ ساخت و تسویه، توسط workflowهای برنامه فراخوانی می‌شوند.')+paragraph('گسترش بعدی: تغییر عمدهٔ مستقل در ورود، بازیابی یا پروفایل می‌تواند شکستن بیشتر AccountsService را توجیه کند. در این تحویل، گروه‌بندی موجودِ حساب‌ها حفظ شده و تغییر رفتاری در آن انجام نشده است.'))
    page('۴. قراردادهای کوچک‌تر برای workflowها', table(['مصرف‌کننده','قراردادهای اصلی بعد از اصلاح'],[
        ['CheckoutUseCase',code('CatalogReadPort, StockAvailabilityPort, OrderCreationPort, AccountsPort, CartPort, UnitOfWork')],
        ['OrderPaymentService',code('CatalogReadPort, OrderStockPort, OrderPaymentPort, PaymentPort, UnitOfWork')],
        ['ProductManagementService',code('CatalogAdminPort, StockManagementPort, UnitOfWork')],
        ['ProductBrowsingService',code('CatalogBrowsePort, StockReadPort, SalesReadPort, FeedbackPort')],
    ])+paragraph('قراردادهای Browse و Admin از CatalogReadPort، قرارداد مدیریت موجودی از StockReadPort و قرارداد کسر سفارش از StockAvailabilityPort ارث می‌برند. adapter مشترک می‌تواند چند قرارداد کوچک را هم‌زمان پیاده کند؛ مصرف‌کننده فقط بخش موردنیاز را دریافت می‌کند.')+paragraph('حذف interfaceهای قدیمی، APIهای ماژول‌ها را تغییر نداده است. Repositoryها و Entityها بین ماژول‌ها مبادله نمی‌شوند و ارتباط ماژول‌ها از DTO و شناسه انجام می‌شود.'))
    figure('class-workflows','۵. نمودار کلاس: لایهٔ هماهنگی','پیکان توخالی نشان‌دهندهٔ تعمیم interface و پیکان ساده وابستگی مصرف‌کننده است. این نما روی قراردادهای اصلاح‌شده تمرکز دارد؛ جزئیات همهٔ کلاس‌ها در code-inventory.json آمده است.','src/workflows/application/port/out/; src/workflows/application/usecase/')
    for module,title in [('accounts','حساب‌ها'),('catalog','کاتالوگ'),('inventory','موجودی'),('cart','سبد'),('ordering','سفارش'),('payment','پرداخت'),('feedback','بازخورد')]:
        figure('class-'+module,'نمودار کلاس: '+title,'Entityها، Value Objectها، قراردادهای Repository و realization پیاده‌سازی‌های حافظه‌ای نشان داده شده‌اند. نمای UML گزیدهٔ رفتارهای دامنه را نمایش می‌دهد؛ منبع مرجع همهٔ امضاها، inventory و فایل‌های Java است.','src/modules/'+module+'/; src/shared/infrastructure/memory/')
    figure('object-paid-order','۶. نمودار شیء: سفارش پرداخت‌شده','این snapshot از اجرای Phase2Snapshot.java به دست آمده است. دو واحد با قیمت 100.5 خریداری شده؛ مبلغ 201 و موجودی نهایی 3 است. شناسه‌ها UUIDهای واقعی همان اجرای ثبت‌شده هستند؛ پیکان نقطه‌چین فقط تطابق مقدار شناسه را بیان می‌کند.','docs/examples/Phase2Snapshot.java; docs/evidence/runtime-snapshot.json')
    figure('activity-checkout','۷. نمودار فعالیت: ثبت سفارش','ثبت سفارش و خالی‌شدن سبد در یک UnitOfWork قرار دارند. خروجی سفارش UNPAID است و checkout موجودی را کاهش نمی‌دهد.','src/workflows/application/usecase/CheckoutUseCase.java')
    figure('activity-payment','۸. نمودار فعالیت: تأیید پرداخت','شاخه‌های نتیجهٔ درگاه، تأیید تکراری، اعتبارسنجی موجودی و rollback محلی مطابق مسیرهای کد نمایش داده شده‌اند.','src/workflows/application/usecase/OrderPaymentService.java; src/modules/payment/application/usecase/PaymentService.java')
    figure('activity-payment-commit','نمودار فعالیت: ثبت محلی تسویه','این زیرفعالیت داخل callback واحد کار اجرا می‌شود. در خطا، checkpointها بازیابی و ادامهٔ عملیات قطع می‌شود؛ خطاهای کسب‌وکار به REJECTED تبدیل می‌شوند.','src/workflows/application/usecase/OrderPaymentService.java; src/workflows/infrastructure/transaction/InMemoryUnitOfWork.java')
    figure('component-system','۹. نمودار کامپوننت','کامپوننت‌ها مرزهای منطقی یک monolith هستند؛ سرویس شبکه‌ای مستقل یا Maven submodule نیستند. وابستگی هر ماژول به shared kernel برای خوانایی در یادداشت نمودار بیان شده است.','src/bootstrap/Shop.java; src/modules/*/infrastructure/integration/; src/workflows/infrastructure/integration/')
    figure('deployment-system','۱۰. نمودار استقرار','برنامه و درگاه نمایشی در یک JVM روی یک ماشین اجرا می‌شوند. اتصال Maven Central فقط برای build و دریافت وابستگیِ cacheنشده است و وابستگی runtime برنامه نیست.','pom.xml; src/bootstrap/Main.java; src/bootstrap/Shop.java')
    figure('sequence-payment','۱۱. نمودار Sequence: بخش امتیازی','توالی اصلی موفقیت تأیید پرداخت و مرز UnitOfWork نشان داده شده است. فراخوانی adapterها به API ماژول متناظر به‌صورت خلاصه نمایش داده شده؛ تعامل Gateway واقعیِ خارجی در پروژه وجود ندارد.','src/workflows/application/usecase/OrderPaymentService.java; src/workflows/infrastructure/transaction/InMemoryUnitOfWork.java')
    page('۱۲. گردش‌کار Git و مسئولیت گروه', paragraph('مخزن مشترک '+code('github.com/mrslnce/shop')+' دارای شاخه‌های main، develop، dev-matin و dev-pori است. این تحویل در Feature Branch منشعب از dev-matin آماده شده است. نام شاخه‌ها و مسئولیت‌ها طبق اعلام اعضا ثبت شده‌اند.')+'<pre dir="ltr">main\n└── develop\n    ├── dev-matin\n    │   └── feature/phase2-design\n    └── dev-pori\n        └── feature/&lt;accounts-task&gt;  (when started by Pouria)</pre>'+paragraph('مسیر ادغام لازم: Feature به شاخهٔ شخصی با Pull Request، سپس شاخهٔ شخصی به develop با Pull Request و تأیید عضو دیگر، و در پایان develop به main. Feature مستقیم به develop یا main ادغام نمی‌شود.')+table(['مورد','وضعیت واقعی این بسته'],[
        ['سورس و اصلاح SOLID','آماده و تست‌شده در feature/phase2-design'],
        ['نمودار و مستند','فایل اصلی PlantUML، SVG، HTML و PDF همراه شواهد کد'],
        ['مشارکت و بازبینی پوریا','باید توسط خود عضو انجام و در GitHub ثبت شود؛ این مستند ادعای انجام آن را ندارد.'],
        ['Pull Request و ادغام نهایی','نیازمند اجرای گردش‌کار و بازبینی واقعی اعضا است؛ main خودکار تغییر نکرده است.'],
    ]))
    page('۱۳. سیاست commit و تحویل نهایی', paragraph('پیام commit انگلیسی، امری، کوتاه و حداکثر 72 نویسه است. هر تغییر مستقل باید commit جدا داشته باشد. نوع‌های مجاز در صورت‌مسئله: '+code('init, feat, fix, style, refactor, docs, chore')+'.')+'<pre dir="ltr">refactor: segregate workflow ports by consumer responsibility\ndocs: add domain class and runtime object diagrams\ndocs: add checkout and payment activity diagrams\ndocs: add component deployment and sequence diagrams\ndocs: add phase two design report and delivery guidance</pre>'+paragraph('کد و اسناد باید بعد از بازبینی در شاخهٔ main نهایی شوند. مستند PDF و لینک مخزن برای تحویل آموزشی استفاده می‌شوند. تاریخچهٔ قبلی بازنویسی نشده و commitهای قبل از این Feature الزاماً قالب سیاست جدید را ندارند.')+paragraph('قبل از اعلام تکمیل کار گروهی، هر دو عضو باید دسترسی مخزن را بررسی کنند، PRها ثبت شوند و فعالیت واقعی هر عضو در تاریخچه قابل مشاهده باشد. ساخت commit با هویت عضو دیگر یا ثبت تأیید به جای او بخشی از این تحویل نیست.'))
    page('۱۴. اعتبارسنجی و قابلیت ردیابی', paragraph('نتیجهٔ ثبت‌شده از گزارش‌های JUnit موجود در '+code('target/surefire-reports')+' استخراج شده است:')+table(['آزمون‌ها','Failure','Error','Skipped'],[[str(validation[k]) for k in ['tests','failures','errors','skipped']]])+table(['مجموعهٔ تست','موضوع'],[
        ['ModuleArchitectureTest','استقلال domain، محدودیت API، نبود cycle، Repository و انطباق مسیر پکیج'],
        ['WorkflowAtomicityTest','خطای پس از clear سبد و خطای پس از آخرین save پرداخت؛ rollback و تلاش دوباره'],
        ['GatewayContractTest / PaymentServiceTest','شناسه و مبلغ رسید، اصالت، retry، idempotency، مالکیت و کمبود موجودی'],
        ['RepositoryContractTest','کپی مستقل و بازیابی checkpoint'],
        ['Account / Catalog / CartOrder / FeedbackInventory / Model / CLI','رفتارهای اصلی و سناریوهای مشتری و مدیر'],
    ])+paragraph('فهرست '+str(len(files))+' فایل Java و hash هر فایل در '+code('docs/evidence/code-inventory.json')+' قرار دارد. نتایج تست در '+code('docs/evidence/validation.json')+' و snapshot اجرای نمونه در '+code('docs/evidence/runtime-snapshot.json')+' نگهداری می‌شوند.')+paragraph('مراجع UML: جزئیات استانداردی نمایش داده شده‌اند؛ فایل جداگانه‌ای از دستورالعمل کارگاه در ورودی این مرحله ارائه نشده است. تطبیق با نکات اختصاصی کارگاه پیش از تحویل آموزشی بر عهدهٔ گروه است.'))
    requirements = [
        ('Class Diagram','docs/uml/class-*.puml; docs/diagrams/class-*.svg'),('Object Diagram','docs/uml/object-paid-order.puml'),
        ('Activity Diagram','docs/uml/activity-checkout.puml; activity-payment.puml'),('Component Diagram','docs/uml/component-system.puml'),
        ('Deployment Diagram','docs/uml/deployment-system.puml'),('SOLID','source commit '+source_commit+'; report sections 3-4'),
        ('Sequence bonus','docs/uml/sequence-payment.puml'),('Design PDF','output/pdf/phase2-design.pdf'),
        ('Editable report','docs/design-report.html; docs/build_design.py'),('Team details','cover; README'),
        ('Branching / peer review','README workflow; real GitHub PRs remain required'),
    ]
    (EVIDENCE/'requirements.json').write_text(json.dumps([{'requirement':a,'evidence':b} for a,b in requirements],ensure_ascii=False,indent=2)+'\n')
    page('۱۵. فایل‌های تحویل و بازتولید',table(['نیازمندی','فایل یا شاهد'],[[a,code(b)] for a,b in requirements])+paragraph('برای بازتولید، ابتدا Maven و JDK نصب‌شده و تست‌های موفق لازم‌اند. برای رندر نمودارها PlantUML و برای ساخت PDF کتابخانه‌های محلی Cairo، Pango و librsvg لازم‌اند. این ابزارهای مستندسازی جزو وابستگی اجرای فروشگاه نیستند.')+'<pre dir="ltr">mvn test\njava -Djava.awt.headless=true -jar /path/to/plantuml.jar \\\n  -tsvg -o ../diagrams docs/uml\npython3 docs/build_design.py --pdf</pre>')
    css='''
    @page { size: A4 landscape; margin: 0; }
    @page portrait { size: A4 portrait; margin:0; }
    @page large { size: A3 landscape; margin:0; }
    * { box-sizing: border-box; }
    body { margin: 0; color: #203647; font: 12pt "Vazirmatn", "DejaVu Sans", sans-serif; line-height: 1.8; }
    .page { width:297mm; height:210mm; padding: 17mm 17mm 15mm; position:relative; break-after:page; overflow:hidden; }
    .page.portrait { width:210mm; height:297mm; page:portrait; }
    .page.portrait .figure { height:203mm; }
    .page.large { width:420mm; height:297mm; page:large; }
    .page.large .figure { height:205mm; }
    .page:last-child { break-after:auto; }
    header { display:flex; direction:ltr; justify-content:space-between; color:#53717d; font: 9pt sans-serif; border-bottom: 1px solid #b6cbd6; padding-bottom:3mm; }
    h1 { font-size:23pt; margin:5mm 0 2mm; color:#133d54; line-height:1.4; }
    h2 { font-size:19pt; color:#33546a; }
    p { margin:2.5mm 0; }
    .subtitle { font: 9pt monospace; color:#53717d; direction:ltr; text-align:left; margin-bottom:2mm; }
    .figure { height:128mm; width:100%; display:flex; justify-content:center; align-items:center; }
    .figure img { max-height:100%; max-width:100%; }
    .caption { font-size:10pt; line-height:1.6; margin:2mm 0; }
    .source { font-size:8pt; line-height:1.3; color:#53717d; direction:ltr; text-align:left; }
    footer { position:absolute; bottom:6mm; left:17mm; right:17mm; display:flex; direction:ltr; justify-content:space-between; font-size:8pt; color:#53717d; }
    table { border-collapse:collapse; width:100%; margin:3mm 0; font-size:10.5pt; line-height:1.6; }
    td,th { border-bottom:1px solid #cfdee5; padding:2.5mm 3mm; text-align:right; vertical-align:top; }
    th { background:#e9f1f5; color:#133d54; }
    tr:nth-child(even) td { background:#f6f9fa; }
    code { font:9pt "DejaVu Sans Mono",monospace; overflow-wrap:anywhere; unicode-bidi:isolate; display:inline-block; }
    pre { direction:ltr; text-align:left; background:#edf4f7; border-left:3px solid #33546a; padding:3mm 5mm; font:10pt monospace; line-height:1.5; }
    .cover { padding-top:5mm; }
    .eyebrow { color:#53717d; font-size:14pt; }
    .callout { border-right:4px solid #33546a; background:#edf4f7; padding:3mm 5mm; margin:4mm 0; font-size:10.5pt; }
    .repo { text-align:center; font-size:15pt; }
    a { color:#23667d; text-decoration:none; }
    '''
    result='<!doctype html><html lang="fa" dir="rtl"><head><meta charset="utf-8"><title>Phase 2 - Store Design</title><style>'+css+'</style></head><body>'+''.join(pages)+'</body></html>'
    (DOCS/'design-report.html').write_text(result)
    print('Generated',len(pages),'report pages;',validation['tests'],'passing tests; source revision',source_commit)
    return records, source_commit


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--pdf',action='store_true')
    parser.add_argument('--source-ref', default='HEAD', help='Git revision used for code evidence')
    parser.add_argument('--test-results', type=Path, default=ROOT/'target/surefire-reports')
    args=parser.parse_args()
    pages, revision = build(args.source_ref, args.test_results)
    if args.pdf:
        destination=ROOT/'output/pdf/phase2-design.pdf'
        destination.parent.mkdir(parents=True,exist_ok=True)
        from render_pdf import render
        render(pages, destination, revision)
        print(destination)


if __name__=='__main__': main()
