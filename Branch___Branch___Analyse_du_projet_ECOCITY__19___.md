# Branch · Branch · Analyse du projet ECOCITY (19) (1) (43)

## You

abda

## You

**Open Business Decisions**  e5tar enti ama tswr ma3ndo l7a9 kan fi 2no uyswr bel wa9t

## ChatGPT

نعتمد أنا القرارات business اللي ناقصة، ونكمّل بيهم الـ **Screen Specification Matrix**. باش نختار حلول منطقية ومتناسقة مع CiviTrack، موش نزيد features من عندي لمجرّد الزيادة.

القرارات هاذم نعتبروهم **Business Decisions v1**: نعتمدوهم في conception، وينجموا يتراجعوا ويتبدّلوا في نسخة لاحقة إذا ظهرت حاجة أقوى في التحليل أو في implementation.

## Open Business Decisions: القرارات المعتمدة

### 1. Gestion des doublons

- كي Admin يحدّد Signalement كـ `DOUBLON`، لازم يربطو بـ Signalement الأصلي.
- الـ Signalement المكرّر ما عادش يتعالج كملف مستقل.
- يبقى موجود في historique مع référence للملف الأصلي.
- Citizen يشوف اللي البلاغ متاعو تْصنّف كمكرّر، وينجم يفتح البلاغ الأصلي.

**السبب:** ما نضيعوش البلاغ، وما نخليوش نفس المشكلة تتعالج مرتين.

### 2. Contestation acceptée

- كي Admin يقبل Contestation على Signalement `RESOLU`، يرجع الملف إلى `VALIDE`.
- يلزم يتعاود تقييمو وتعيينو للـ Service المناسب.
- تاريخ الحالة السابقة وقرار قبول الاعتراض يبقاو محفوظين.
- ما نرجعوش Intervention قديمة إلى الحياة، بل تتعمل Intervention جديدة إذا لزم الأمر.

**السبب:** قبول الاعتراض يعني أن المشكلة مازالت تستحق المعالجة، موش أن التدخل القديم يتعاود آلياً.

### 3. Résolution d'un Signalement

- نهاية Intervention ما تعنيش آلياً أن Signalement تحلّ.
- Agent يسجّل نهاية الأشغال والنتيجة والصور.
- Admin وحدو يعمل القرار النهائي `RESOLU`.
- قرار résolution يستوجب observation أو justification.
- إذا الأشغال ما حلّتش المشكلة، الملف يبقى مفتوح ويتعاود يتوجّه للمعالجة.

**السبب:** نفرّقوا بين نهاية الأشغال وتأكيد حلّ المشكلة. وهذا يتماشى مع القاعدة الموجودة في Cahier de conception.

### 4. Visibilité sur la carte publique

- البلاغات `EN_ATTENTE_VALIDATION` ما تظهرش.
- البلاغات `REJETE` و`DOUBLON` ما تظهرش كبلاغات مستقلة.
- البلاغات المقبولة تظهر من `VALIDE` إلى `RESOLU`.
- البلاغ `RESOLU` يبقى ظاهر، مع Status واضح.
- التفاصيل الحساسة ومعلومات صاحب البلاغ ما تظهرش للعموم.

**السبب:** الخريطة تعطي صورة على المشاكل المقبولة، وحتى المشاكل اللي تم حلّها، من غير كشف معلومات شخصية.

### 5. Report postponement

- تأجيل Intervention يستوجب سبب إجباري.
- السبب يتسجّل في historique.
- يلزم تحديد موعد جديد، أو تسجيل أن الموعد مازال غير محدد مع سبب واضح.
- Citizen يتلقى Notification بالتغيير.

**السبب:** ما نخليوش Intervention تتأجل من غير تفسير أو trace.

### 6. Confirmation de persistance

- Citizen ينجم يأكّد أن المشكلة مازالت موجودة ما دام Signalement موش `RESOLU` ولا `REJETE` ولا `DOUBLON`.
- Confirmation واحدة active لكل Citizen وSignalement.
- ينجم يسحب Confirmation متاعو، مع الاحتفاظ بالعملية في historique.
- بعد résolution، ما عادش ينجم يعمل Confirmation جديدة، لكن ينجم يعمل Contestation.

**السبب:** Confirmation وContestation عندهم وظيفتين مختلفتين.

### 7. Photos et pièces jointes

- Photos initiales: تتضاف وقت إنشاء Signalement.
- Photos complémentaires: تتضاف من Citizen أثناء متابعة الملف، حسب الصلاحيات.
- Photos avant/après intervention: يضيفهم Agent المسؤول على التدخل.
- كل Photo عندها catégorie وتاريخ وصاحب الإضافة.
- الصور تبقى مرتبطة بالـ Signalement أو Intervention المعنية.
- الملفات الخاصة ما تكونش Publicly accessible.

**ملاحظة تقنية:** الـ Backend الحالي يسمح بالـ upload للمستخدمين المصادق عليهم فقط. لذلك رفع الصور في البلاغ المجهول مازال gap يلزمو حلّ تقني، والـ conception ما يلزمهاش تتظاهر اللي الوظيفة موجودة.

## 8. قواعد إضافية نعتمدوها

| القرار | القاعدة |
|---|---|
| Agent permissions | Agent يشوف كان Signalements متاع الـ Service متاعو. |
| Assignment | Assignment واحدة active كحد أقصى لكل Signalement. |
| Transfer | نقل الملف لـ Service آخر يغلق الـ Assignment القديمة ويعمل واحدة جديدة. |
| Priority | Admin وحدو يحدّد Final Priority عند validation. |
| Notification | كل Notification عندها Recipient واحد، وتنجم ترتبط بـ Signalement أو Intervention. |
| Intervention | كل Intervention مرتبطة بـ Affectation، والـ Agent المسؤول لازم ينتمي لنفس Service. |

<FileCite ref_id="turn36file1" /> <FileCite ref_id="turn36file0" />

---

## 9. النتيجة وتأثيرها على الـ UI

القرارات هاذم يفرضوا علينا شوية عناصر في الواجهات:

- **Report Details:** duplicate reference، status history، resolution decision، assignment history.
- **Intervention Details:** postponement reason، work report، before/after photos.
- **Admin Contestations:** قبول أو رفض مع justification.
- **Public Map:** عرض الحالات المقبولة والمحـلولة مع status.
- **Citizen Report Details:** confirmations، comments، photos، contestation.
- **Notifications:** إعلام بتغيير الموعد، تغيير الحالة، والقرارات الإدارية.

هاذم قرارات conception، موش ادّعاء أن الـ Backend الحالي يدعمهم الكل. يلزمنا نحافظوا على الفرق بين الموجود والمطلوب.

---

# المرحلة التالية: Screen Specification Matrix

باش نبداو بالـ Public Space، وبعد Citizen، Agent، Admin.

## A. Public Space

### A1. Public Map

<badge color="success">Screen مستقلة</badge>

<AsyncImage query="modern civic technology public issue reporting interactive map dashboard light theme map markers filters" aspectRatio="16:9" width="100%"/>

| العنصر | Specification |
|---|---|
| Purpose | عرض المشاكل البلدية المقبولة على خريطة عامة. |
| Role | Visitor, Citizen |
| Main Data | Signalements، location، category، status، date |
| Actions | Search, Filter, Open Report Details, Create Report |
| Filters | Category, Status, Date, Geographic area |
| Visibility | VALIDE, AFFECTE, INTERVENTION_PROGRAMMEE, EN_COURS_INTERVENTION, RESOLU |
| Dialogs | Map filters على mobile، report quick preview |
| Empty State | ما فماش Signalements مطابقة للـ filters |
| Error State | Map unavailable / API error |
| Backend Dependency | Public listing + map data API، غير متوفرين في baseline `test` |

### A2. Public Report Details

<badge color="success">Screen مستقلة</badge>

| العنصر | Specification |
|---|---|
| Purpose | عرض التفاصيل العمومية لبلاغ معيّن. |
| Role | Visitor, Citizen |
| Main Data | Title, description, category, location, status, dates, public photos |
| Actions | Back to Map, Create Report, Login |
| Restrictions | لا معلومات شخصية، لا بيانات سرية، لا secret tracking code |
| Sections | Description, Location, Status Timeline, Photos |
| Backend Dependency | Public report detail API، غير متوفر حالياً |

### A3. Create Report Wizard

<badge color="success">Screen مستقلة</badge>

نستعمل Wizard واحد للـ Visitor والـ Citizen، مع اختلاف بسيط في الـ authentication والـ submission.

<AsyncImage query="modern civic issue reporting multi step form wizard location map photo upload interface light UI" aspectRatio="16:9" width="100%"/>

| Step | Content |
|---|---|
| 1. Description | Title, description, problem category |
| 2. Location | GPS, map selection, address |
| 3. Questionnaire | Dynamic questionnaire حسب نوع المشكلة |
| 4. Photos | Optional attachments |
| 5. Review | Summary + confirmation |
| 6. Submission | Confirmation and tracking information |

**Business rules:**
- Visitor ينجم يعمل report anonymous أو يسجّل الدخول.
- Citizen المصادق عليه يعمل report مرتبط بحسابو.
- Questionnaire definition تتحمّل من Backend، والـ version تتحدد server-side.
- Anonymous submission لازمها reference وsecret code.
- الصور اختيارية، لكن anonymous upload عندو gap تقني حالياً.

**Dialogs / subcomponents:**
- Location picker
- Photo preview
- Remove attachment confirmation
- Leave wizard confirmation
- Submission success

**Backend Dependency:** `POST /api/signalements/creation` موجود، لكن Questionnaire GET والـ anonymous upload مازالوا غير متوفرين في baseline.

### A4. Anonymous Tracking

<badge color="success">Screen مستقلة</badge>

| العنصر | Specification |
|---|---|
| Purpose | متابعة بلاغ من غير حساب. |
| Role | Visitor |
| Inputs | Reference + Secret Code |
| Main Data | Report details, current status, status history |
| Actions | Track, Open Report Details, Link to Account |
| Security | Secret code verification، ما يظهرش في URL |
| Error | Invalid reference/code، report not found |
| Backend Dependency | Anonymous tracking API غير متوفر حالياً |

### A5. Login

<badge color="success">Screen مستقلة</badge>

| العنصر | Specification |
|---|---|
| Purpose | Authentication |
| Role | Visitor, Citizen, Agent, Admin |
| Inputs | Email, Password |
| Actions | Login, Show/Hide Password, Forgot Password |
| Success | Redirect حسب Role |
| Error | Invalid credentials, network error, inactive account |
| Backend Dependency | Login API موجود |

### A6. Registration

<badge color="success">Screen مستقلة، pending backend</badge>

| العنصر | Specification |
|---|---|
| Purpose | إنشاء حساب Citizen |
| Role | Visitor |
| Inputs | Name, email, password, phone حسب متطلبات الحساب |
| Actions | Register, Accept Terms, Return to Login |
| Success | Account created / verification pending حسب السياسة |
| Backend Dependency | Registration API غير متوفر حالياً |

**قرار conception:** Registration تكون Citizen-only. ما فماش public registration للـ Agent أو Admin، خاطر الحسابات الإدارية لازم تتعمل من الإدارة.

---

هاذي أول مجموعة من الـ Matrix. باش ما نخلطوش بين الـ screens والـ dialogs والـ components، كل مجموعة باش تتراجع بنفس الطريقة قبل ما نثبت العدد النهائي.

## You

bahi kamel

## ChatGPT

نكملوا بالـ **Citizen Space، Agent Space، وAdministrator Space**. باش نحافظ على نفس القاعدة: كل Screen عندها Purpose واضح، والـ actions والـ business rules والـ Backend dependencies متاعها محدّدين. الـ dialogs والـ tabs ما نحسبوهمش Screens مستقلة إلا إذا عندهم navigation وworkflow مستقل.

# B. Citizen Space

الـ Citizen عندو نفس الـ Public features، وزيد عليهم gestion متاع حسابو والـ Signalements متاعو والتفاعل معاهم.

## B1. Citizen Dashboard

<badge color="success">Screen مستقلة</badge>

<AsyncImage query="modern civic citizen dashboard urban issue reporting statistics recent reports light blue navy sidebar interface" aspectRatio="16:9" width="100%"/>

| العنصر | Specification |
|---|---|
| Purpose | إعطاء نظرة عامة على نشاط المواطن وبلاغاتو. |
| Role | Citizen |
| Main Data | عدد البلاغات، توزيع الحالات، آخر التحديثات، notifications |
| Actions | Create Report, View My Reports, Open Notifications, Open Report |
| Sections | Summary cards, Recent Reports, Recent Activity |
| Filters | Period, Status |
| Empty State | Welcome message + Create First Report |
| Error State | Dashboard data unavailable |
| Backend Dependency | Citizen dashboard aggregation API غير متوفر حالياً |

**ملاحظة:** الـ Dashboard ما يلزمهاش تعاود تعرض كل البلاغات. تعرض Summary وRecent Reports، والـ gestion الكاملة تكون في My Reports.

## B2. My Reports

<badge color="success">Screen مستقلة</badge>

| العنصر | Specification |
|---|---|
| Purpose | عرض وإدارة البلاغات المرتبطة بحساب المواطن. |
| Role | Citizen |
| Main Data | Reference, title, category, date, status, location |
| Actions | Search, Filter, Sort, Open Details, Create Report |
| Filters | Status, Category, Date |
| Views | List / Grid |
| Empty State | No reports yet |
| Backend Dependency | Authenticated reports listing API غير متوفر حالياً |

**قواعد:**
- المواطن يشوف البلاغات اللي مرتبطة بحسابو فقط.
- البلاغات المجهولة ما تظهرش في القائمة إلا بعد ربطها بالحساب والتحقق من Reference وSecret Code.
- ما نعملوش screen مستقلة للـ anonymous reports linked، خاطر هي جزء من My Reports.

## B3. Report Details

<badge color="success">Screen مشتركة بين Citizen / Agent / Admin</badge>

<AsyncImage query="civic issue report details page status timeline photos comments assignment information clean dashboard UI" aspectRatio="16:9" width="100%"/>

هاذي من أهم Screens في CiviTrack. نفس الهيكل الأساسي يتعاود حسب الـ Role، أما البيانات والأزرار والصلاحيات يتبدّلوا.

| Section | Content |
|---|---|
| Header | Reference, title, status, priority |
| Description | Problem description, category, location |
| Map | Report location |
| Photos | Initial and complementary photos |
| Status Timeline | Full status history |
| Comments | Citizen and authorized staff comments |
| Confirmations | Number of active confirmations |
| Interventions | Intervention summary and history |
| Assignment | Current service and assignment history |
| Contestations | Citizen contestations and Admin decisions |

**Citizen Actions:**
- Add Comment
- Add Complementary Photo
- Confirm Problem Still Exists
- Withdraw Confirmation
- Contest Resolution, only when status is `RESOLU`
- View Status History
- Link Anonymous Report, where applicable

**Admin Actions:**
- Validate / Reject
- Set Final Priority
- Assign / Transfer Service
- Mark Duplicate
- Resolve Report
- Review Contestation

**Agent Actions:**
- Consult assigned report
- Add observations/comments
- Manage interventions
- Add intervention photos

**Important:** ما نعرضوش كل الـ Actions لكل Role. الـ UI يطبّق permissions حسب الدور وحالة الـ Signalement.

**Backend Dependency:** Report detail/list APIs، comments، confirmations، contestations، assignment، resolution APIs مازالوا غير متوفرين في baseline `test`. الـ Attachments APIs موجودة للمستخدمين المصادق عليهم.

## B4. Notifications Center

<badge color="success">Screen مشتركة</badge>

| العنصر | Specification |
|---|---|
| Purpose | عرض جميع الإشعارات للمستخدم. |
| Role | Citizen, Agent, Admin |
| Main Data | Title, message, date, read/unread, related entity |
| Actions | Open Related Report, Open Intervention, Mark as Read |
| Filters | All, Unread |
| Empty State | No notifications |
| Error State | Notifications unavailable |
| Backend Dependency | GET notifications وGET unread موجودان. Mark as Read غير متوفر حالياً. |

**قرار UI:** Notification Bell في Topbar تفتح Preview Panel، وNotifications Center هي الصفحة الكاملة. ما نعملوش صفحة منفصلة لكل Role.

## B5. Profile

<badge color="success">Screen مشتركة</badge>

| Tab | Content |
|---|---|
| Personal Information | Name, email, phone |
| Security | Change Password |
| Notification Preferences | In-app, Email, SMS preferences |
| Account | Account information and logout |

**Actions:** Edit Profile, Save Changes, Change Password, Update Preferences, Logout.

**Backend Dependency:** Profile update، password change، preferences APIs غير متوفرة حالياً في baseline `test`.

## Citizen Dialogs / Subflows

هاذم ما يستحقوش Screens مستقلة:

| Dialog / Subflow | Purpose | Rules |
|---|---|---|
| Link Anonymous Report | ربط بلاغ مجهول بالحساب | Reference + Secret Code verification |
| Add Comment | إضافة تعليق | مرتبط ببلاغ معيّن |
| Add Photo | إضافة صورة تكميلية | مرتبطة بالبلاغ |
| Confirm Persistence | تأكيد استمرار المشكلة | Confirmation active واحدة لكل Citizen/Report |
| Withdraw Confirmation | سحب التأكيد | التاريخ يبقى محفوظ |
| Contest Resolution | الاعتراض على الحل | فقط بعد `RESOLU` |
| Logout Confirmation | تأكيد الخروج | إذا يلزم |

<FileCite ref_id="turn36file1" /> <FileCite ref_id="turn36file0" />

---

# C. Agent Space

الـ Agent يخدم على البلاغات التابعة للـ Service متاعو. ما عندوش صلاحيات الإدارة المركزية.

## C1. Agent Dashboard

<badge color="success">Screen مستقلة</badge>

<AsyncImage query="municipal maintenance field agent dashboard work orders scheduled interventions statistics modern enterprise dashboard" aspectRatio="16:9" width="100%"/>

| العنصر | Specification |
|---|---|
| Purpose | متابعة العمل اليومي للـ Agent. |
| Role | Agent |
| Main Data | Assigned reports, pending interventions, scheduled work, active interventions |
| Actions | Open Report, Open Intervention, View Service Reports |
| Sections | Work Summary, Upcoming Interventions, Recent Assigned Reports |
| Filters | Date, Status |
| Empty State | No assigned work |
| Backend Dependency | Agent dashboard aggregation API غير متوفر حالياً |

**ملاحظة:** ما نعرضوش Global Statistics للـ Agent. البيانات تكون محصورة في Service متاعو.

## C2. Service Reports

<badge color="success">Screen مستقلة</badge>

| العنصر | Specification |
|---|---|
| Purpose | عرض البلاغات المسندة للـ Service متاع Agent. |
| Role | Agent |
| Main Data | Reference, title, priority, status, date, location |
| Actions | Search, Filter, Sort, Open Details |
| Filters | Status, Priority, Category, Date |
| Restriction | Only reports assigned to Agent's Service |
| Empty State | No reports assigned |
| Backend Dependency | Service-scoped report listing API غير متوفر حالياً |

**قرار:** ما نعملوش شاشة Agent Reports وشاشة Assigned Reports منفصلتين. نفس الصفحة تعرض البلاغات حسب الـ Assignment.

## C3. Interventions

<badge color="success">Screen مستقلة</badge>

<AsyncImage query="field service management interventions schedule work orders calendar table dashboard light theme" aspectRatio="16:9" width="100%"/>

| العنصر | Specification |
|---|---|
| Purpose | تنظيم ومتابعة التدخلات الميدانية. |
| Role | Agent |
| Main Data | Intervention ID, report, date, status, responsible agent |
| Actions | Search, Filter, Open Details |
| Views | List / Calendar |
| Filters | Planned, In Progress, Completed, Postponed, Cancelled |
| Empty State | No interventions |
| Backend Dependency | Interventions listing API غير متوفر حالياً |

**Intervention Statuses:**
- `PLANIFIEE`
- `EN_COURS`
- `TERMINEE`
- `ANNULEE`
- `REPORTEE`

## C4. Intervention Details

<badge color="success">Screen مستقلة</badge>

| Section | Content |
|---|---|
| Header | Intervention reference, status |
| Related Report | Signalement summary |
| Schedule | Planned date and time |
| Responsible Agent | Assigned Agent |
| Work Details | Work performed |
| Observations | Technical notes |
| Photos | Before / After |
| History | Intervention status changes |

**Agent Actions:**

| Action | Rule |
|---|---|
| Schedule | تحديد موعد التدخل |
| Start | تحويل الحالة إلى `EN_COURS` |
| Finish | تسجيل نهاية الأشغال والنتيجة |
| Postpone | سبب إجباري + الموعد الجديد أو عدم تحديده |
| Cancel | تسجيل سبب الإلغاء |
| Add Photos | صور مرتبطة بالتدخل |
| Add Observations | توثيق الملاحظات |

**قاعدة أساسية:** `TERMINEE` ما تعنيش `RESOLU`. نهاية التدخل ما تبدّلش حالة Signalement وحدها.

## C5. Service Statistics

<badge color="success">Screen مستقلة</badge>

| العنصر | Specification |
|---|---|
| Purpose | متابعة أداء Service. |
| Role | Agent |
| Main Data | Reports by status, interventions, completed work, delays |
| Filters | Period, Category |
| Charts | Status distribution, intervention activity, monthly trends |
| Restriction | Data limited to Agent's Service |
| Backend Dependency | Service statistics API غير متوفر حالياً |

**ملاحظة:** الإحصائيات اللي تخص Service كامل تظهر حسب الصلاحيات الممنوحة للـ Agent. ما نعرضوش معلومات Service آخر.

## Agent Dialogs / Subflows

| Dialog | Purpose |
|---|---|
| Schedule Intervention | تحديد الموعد |
| Start Intervention | تأكيد بداية التدخل |
| Finish Intervention | إدخال الأشغال والملاحظات والصور |
| Postpone Intervention | تسجيل سبب التأجيل والموعد الجديد |
| Cancel Intervention | تسجيل سبب الإلغاء |
| Add Observation | إضافة ملاحظة |
| Add Before/After Photo | رفع صورة مرتبطة بالتدخل |

<FileCite ref_id="turn36file1" /> <FileCite ref_id="turn36file0" />

---

# D. Administrator Space

الـ Administrator عندو صلاحيات الإدارة المركزية: validation، priority، assignment، services، agents، geographic zones، contestations، والإحصائيات العامة.

## D1. Administrator Dashboard

<badge color="success">Screen مستقلة</badge>

<AsyncImage query="municipal administration smart city operations dashboard civic reports analytics navy sidebar light interface" aspectRatio="16:9" width="100%"/>

| العنصر | Specification |
|---|---|
| Purpose | نظرة عامة على نشاط CiviTrack. |
| Role | Admin |
| Main Data | Total reports, pending validation, active interventions, resolved reports, contestations |
| Actions | Open Validation, Open Reports, Open Assignments, Open Contestations |
| Sections | KPI cards, Reports Overview, Status Distribution, Recent Activity |
| Filters | Date, Category, Zone, Service |
| Empty State | No activity for selected period |
| Backend Dependency | Global dashboard aggregation API غير متوفر حالياً |

**قرار:** الـ Dashboard تعرض مؤشرات عامة وShortcuts. ما نكرروش فيها كل تفاصيل صفحات الإدارة.

## D2. All Reports

<badge color="success">Screen مستقلة</badge>

| العنصر | Specification |
|---|---|
| Purpose | إدارة ومراقبة جميع البلاغات. |
| Role | Admin |
| Main Data | Reference, title, category, status, priority, date, zone, assigned service |
| Actions | Search, Filter, Sort, Open Details |
| Filters | Status, Priority, Category, Zone, Service, Date |
| Views | Table / Map |
| Empty State | No reports found |
| Backend Dependency | Admin reports listing API غير متوفر حالياً |

**قرار:** Validation Queue ما تكونش Screen مستقلة. تكون Tab أو Filter داخل All Reports.

## D3. Validation Queue

<badge color="success">Tab داخل All Reports</badge>

| العنصر | Specification |
|---|---|
| Purpose | معالجة البلاغات الجديدة في انتظار قرار Admin. |
| Role | Admin |
| Main Data | Pending reports, details, photos, questionnaire responses, location |
| Actions | Validate, Reject, Check Duplicate |
| Filters | Category, Date, Zone |
| Empty State | No reports waiting for validation |
| Backend Dependency | POST Validate/Reject موجود، لكن GET listing للـ pending reports غير متوفر حالياً |

**Validation Workflow:**

1. Admin يفتح البلاغ.
2. يراجع البيانات والموقع والصور والإجابات.
3. يتحقق من وجود Duplicate.
4. يقرّر Validate أو Reject.
5. إذا Validate، يحدّد Final Priority.
6. يسجّل القرار في Status History.

**ملاحظة:** إذا البلاغ Duplicate، يلزم تحديد البلاغ الأصلي.

## D4. Assignments Management

<badge color="success">Screen مستقلة</badge>

<AsyncImage query="work order assignment management dashboard service teams allocation table interface" aspectRatio="16:9" width="100%"/>

| العنصر | Specification |
|---|---|
| Purpose | إدارة توزيع البلاغات على الخدمات. |
| Role | Admin |
| Main Data | Report, current service, assignment date, status, history |
| Actions | Assign, Transfer, View History |
| Filters | Service, Zone, Date, Assignment Status |
| Empty State | No assignments |
| Backend Dependency | Assignment management APIs غير متوفرة حالياً |

**Rules:**
- Assignment واحدة Active كحد أقصى لكل Signalement.
- نقل البلاغ يغلق الـ Assignment القديمة.
- تتعمل Assignment جديدة للخدمة الجديدة.
- تاريخ التعيينات القديمة يبقى محفوظ.

**Dialogs:**
- Assign Service
- Transfer Assignment
- View Assignment History

## D5. Contestations Management

<badge color="success">Screen مستقلة</badge>

| العنصر | Specification |
|---|---|
| Purpose | مراجعة اعتراضات المواطنين على البلاغات المحلولة. |
| Role | Admin |
| Main Data | Citizen, report, contestation reason, date, status |
| Actions | Review, Accept, Reject |
| Filters | Pending, Accepted, Rejected, Date |
| Empty State | No pending contestations |
| Backend Dependency | Contestations APIs غير متوفرة حالياً |

**Workflow:**
1. Admin يفتح Contestion.
2. يراجع سبب الاعتراض والبلاغ والصور.
3. يقرّر Accept أو Reject.
4. يضيف Justification.
5. إذا Accept، يرجع Signalement إلى `VALIDE` حسب القرار اللي اعتمدناه.
6. يتم حفظ القرار والـ Status History.

## D6. Services Management

<badge color="success">Screen مستقلة</badge>

| Tab | Content |
|---|---|
| Services List | قائمة الخدمات البلدية |
| Service Details | اسم الخدمة، الوصف، الحالة |
| Competencies | أنواع المشاكل اللي تتكفل بها الخدمة |
| Geographic Coverage | المناطق التابعة للخدمة |

**Actions:**
- Create Service
- Edit Service
- Activate / Deactivate
- Manage Competencies
- Manage Geographic Coverage

**Backend Dependency:** Services وCompetencies APIs غير متوفرة حالياً.

**قرار:** Competencies تكون Tab داخل Services Management، موش Screen مستقلة.

## D7. Agents Management

<badge color="success">Screen مستقلة</badge>

| العنصر | Specification |
|---|---|
| Purpose | إدارة حسابات الموظفين والـ Agents. |
| Role | Admin |
| Main Data | Name, email, service, account status |
| Actions | Create Agent, Edit Agent, Activate/Deactivate, View Details |
| Filters | Service, Account Status |
| Empty State | No agents registered |
| Backend Dependency | Agents management APIs غير متوفرة حالياً |

**Business Rule:** كل Agent ينتمي إلى Service واحدة بالضبط، حسب النموذج المعتمد.

## D8. Geographic Zones Management

<badge color="success">Screen مستقلة</badge>

<AsyncImage query="geographic administrative zone management map polygon boundaries GIS interface urban city dashboard" aspectRatio="16:9" width="100%"/>

| العنصر | Specification |
|---|---|
| Purpose | إدارة التقسيم الجغرافي المستعمل في البلاغات والتعيينات. |
| Role | Admin |
| Main Data | Zone name, geographic boundaries, related services |
| Actions | Create Zone, Edit Zone, View on Map |
| Filters | Name, Geographic Area |
| Main View | Interactive Map + Zones List |
| Backend Dependency | Geographic zones API غير متوفر حالياً |

## D9. Global Statistics

<badge color="success">Screen مستقلة</badge>

| العنصر | Specification |
|---|---|
| Purpose | تحليل الأداء العام للمنصة. |
| Role | Admin |
| Main Data | Reports, resolution time, intervention activity, service performance |
| Filters | Period, Category, Zone, Service |
| Visualizations | KPIs, Bar Charts, Line Charts, Distribution |
| Actions | Filter, Export Report |
| Backend Dependency | Global statistics API غير متوفر حالياً |

**قرار:** Global Statistics تختلف عن Dashboard:

- Dashboard: متابعة سريعة + Actions.
- Global Statistics: تحليل مفصّل + Comparisons + Trends.

## Admin Dialogs / Subflows

| Dialog | Purpose |
|---|---|
| Validate Report | تأكيد قبول البلاغ |
| Reject Report | رفض مع سبب |
| Mark Duplicate | ربط البلاغ ببلاغ أصلي |
| Set Priority | تحديد الأولوية |
| Assign Service | تعيين خدمة |
| Transfer Service | نقل التعيين |
| Resolve Report | قرار نهائي بالحل مع Justification |
| Review Contestation | قبول أو رفض الاعتراض |
| Create/Edit Service | إدارة خدمة |
| Manage Competencies | ربط أنواع المشاكل بالخدمات |
| Create/Edit Agent | إدارة Agent |
| Create/Edit Zone | إدارة Zone |

<FileCite ref_id="turn36file1" /> <FileCite ref_id="turn36file0" />

---

# E. Shared Application Shell

الـ Shell مشتركة بين Citizen وAgent وAdmin بعد Login. الـ Public Space عندها Navigation أبسط، من غير Sidebar إدارية.

<AsyncImage query="modern civic technology application shell navy collapsible sidebar top navigation notification bell user profile light theme" aspectRatio="16:9" width="100%"/>

| Component | Specification |
|---|---|
| Sidebar | Navigation حسب Role |
| Topbar | Page title, breadcrumbs, notifications, profile |
| Main Content | الشاشة الحالية |
| Notification Panel | Preview للإشعارات |
| Profile Menu | Profile, Settings, Logout |
| Responsive Navigation | Collapsed sidebar / mobile drawer |

**Role-specific Sidebar:**

| Citizen | Agent | Admin |
|---|---|---|
| Dashboard | Dashboard | Dashboard |
| My Reports | Service Reports | All Reports |
| Public Map | Interventions | Assignments |
| Notifications | Service Statistics | Contestations |
| Profile | Notifications | Services |
|  | Profile | Agents |
|  |  | Geographic Zones |
|  |  | Global Statistics |
|  |  | Notifications |
|  |  | Profile |

---

# F. Shared Components Inventory

هاذم reusable components، ما نحسبوهمش Screens.

| Component | Usage |
|---|---|
| Status Badge | يعرض حالة Signalement أو Intervention مع icon وtext |
| Priority Badge | يعرض الأولوية |
| Search Bar | البحث في القوائم |
| Filter Bar | تصفية البيانات |
| Data Table | عرض البلاغات، الخدمات، Agents |
| Pagination | تقسيم النتائج |
| Map | عرض المواقع والمناطق |
| Map Marker | تمثيل Signalement |
| Map Popup | Preview سريع للبلاغ |
| Notification Bell | الإشعارات في Topbar |
| Notification Item | عنصر إشعار |
| Confirmation Dialog | تأكيد عملية حساسة |
| Modal | عرض Forms أو Details مختصرة |
| Form Input | Text, Email, Password, Number |
| Select | اختيار Category, Service, Status |
| Date Picker | تحديد التواريخ |
| File Upload | رفع الصور |
| Image Viewer | مشاهدة الصور |
| Empty State | حالة القائمة الفارغة |
| Loading State | تحميل البيانات |
| Error State | عرض أخطاء API |
| Toast | نجاح أو فشل العملية |
| Tabs | تقسيم المحتوى داخل Screen |
| Tooltip | توضيح Actions |
| Checkbox / Radio / Toggle | Form Controls |

---

# G. Consolidation: شنوة Screen وشنوة لا؟

هنا نثبتوا الهيكلة الأولية ونمنعوا تضخّم عدد الصفحات بلا سبب.

| Feature | Final Classification |
|---|---|
| Public Map | Screen |
| Public Report Details | Screen |
| Create Report Wizard | Screen |
| Anonymous Tracking | Screen |
| Login | Screen |
| Registration | Screen |
| Citizen Dashboard | Screen |
| My Reports | Screen |
| Report Details | Shared Screen |
| Notifications Center | Shared Screen |
| Profile | Shared Screen |
| Agent Dashboard | Screen |
| Service Reports | Screen |
| Interventions | Screen |
| Intervention Details | Screen |
| Service Statistics | Screen |
| Admin Dashboard | Screen |
| All Reports | Screen |
| Validation Queue | Tab |
| Assignments Management | Screen |
| Contestations Management | Screen |
| Services Management | Screen |
| Agents Management | Screen |
| Geographic Zones Management | Screen |
| Global Statistics | Screen |
| Questionnaire | Step داخل Create Report Wizard |
| Notification Preferences | Tab داخل Profile |
| Security Settings | Tab داخل Profile |
| Service Competencies | Tab داخل Services Management |
| Assignment History | Section داخل Report Details / Assignments |
| Confirmation | Action داخل Report Details |
| Contestation | Dialog / Form |
| Comments | Section داخل Report Details |

<box border radius="lg" padding={3} gap={2}>
  **النتيجة الأولية للـ Screen Inventory**

  <grid columns={2} gap={3}>
    <grid-item>
      <title size="2xl" color="default" tabularNums>25</title>
      <text color="secondary" size="xs">Screens / pages candidates</text>
    </grid-item>
    <grid-item>
      <title size="2xl" color="default" tabularNums>10+</title>
      <text color="secondary" size="xs">Dialogs and subflows</text>
    </grid-item>
  </grid>
  <divider color="subtle"/>
  <text color="secondary" size="xs">العدد 25 هو مجموع الـ screens المصنفة في الجدول، مع احتساب Report Details وNotifications وProfile مرة واحدة كـ Shared Screens. مازال يلزمنا نراجعوا الـ Navigation والـ data contracts قبل تثبيته نهائياً.</text>
</box>

## H. Backend Readiness مقابل UI

مهم برشة نفرّقوا بين تصميم Screen وبين إمكانية تشغيلها حالياً.

| Feature | Backend on `test` |
|---|---|
| Login / Logout | <badge color="success">Available</badge> |
| Create Signalement | <badge color="success">Available</badge> |
| Attachment Management | <badge color="success">Available</badge> |
| List Notifications | <badge color="success">Available</badge> |
| Unread Notifications | <badge color="success">Available</badge> |
| Validate / Reject | <badge color="success">Available</badge> |
| Public Map / Reports | <badge color="warning">Missing API</badge> |
| Report Listing / Details | <badge color="warning">Missing API</badge> |
| Questionnaire Definition | <badge color="warning">Missing API</badge> |
| Anonymous Tracking | <badge color="warning">Missing API</badge> |
| Registration / Profile | <badge color="warning">Missing API</badge> |
| Assignment / Intervention | <badge color="warning">Missing API</badge> |
| Comments / Confirmations | <badge color="warning">Missing API</badge> |
| Contestations | <badge color="warning">Missing API</badge> |
| Services / Agents / Zones | <badge color="warning">Missing API</badge> |
| Statistics | <badge color="warning">Missing API</badge> |

هذا audit للـ HTTP routes في baseline `test`، موش حكم بأن الـ Services الداخلية ما فيها حتى logic. وما احتسبتش `GET /api/auth/me` الموجود في feature branch، لأنه موش بعد في `test`.

---

# I. شنوّة يلزم قبل Stitch؟

الـ Screen Matrix ولات عندنا كـ draft متكامل، أما قبل ما نحولوها إلى Design، يلزمنا نعملوا 3 مراجعات:

1. **Navigation Audit:** نتثبتوا من كل انتقال بين Screens والـ role permissions.
2. **Screen Data Specification:** نحددوا لكل Screen الحقول والـ data source والـ actions والـ states.
3. **Backend/UI Gap Audit:** نربطوا كل Action بالـ HTTP endpoint الموجود أو المطلوب.

بعد المراجعات هاذم، نكونوا نعرفوا بالضبط شنوّة باش نصمّموا في Stitch وشنوة يلزم يتكمّل في Backend. ما نبدأوش Dashboard designs قبل ما تكون الصورة كاملة.

**الوثيقة الحالية هي conception draft، موش موافقة نهائية على كل تفاصيل الـ Business Rules ولا العدد النهائي للـ Screens.**

## You

nabdo

## ChatGPT

نبدأو بالمرحلة الأولى: **Navigation Audit**.

الهدف موش نرسموا Sidebar وخلاص. يلزمنا نحدّدوا كيفاش المستخدم يتنقّل بين صفحات CiviTrack، شنوّة يشوف حسب الـ Role، وشنوّة يصير كي يحاول يدخل لصفحة ما عندوش صلاحية ليها.

# 1. Navigation Architecture

نعتمدوا 3 مستويات:

1. **Public Navigation:** للـ Visitor، من غير Authentication.
2. **Authenticated Navigation:** تتبدّل حسب Role: Citizen، Agent، Admin.
3. **Contextual Navigation:** تنقّل داخل Report Details، Intervention Details، Forms والـ Dialogs.

<box border radius="lg" padding={3} gap={3}>
  **CiviTrack Navigation Structure**
  <box background="rgba(32,166,154,0.10)" radius="md" padding={3} align="center">
    **Public Space**

    <text color="secondary" size="xs">Public Map · Public Report Details · Create Report · Anonymous Tracking · Login · Registration</text>
  </box>
  <box align="center">
    <icon name="arrow-down" color="secondary" size="lg"/>
    <text color="secondary" size="xs">Authentication + Role Resolution</text>
  </box>
  <grid columns={3} gap={2}>
    <grid-item>
      <box border radius="md" padding={2} gap={2}>
        **Citizen**
        <divider color="subtle"/>
        <text size="xs">Dashboard</text>
        <text size="xs">My Reports</text>
        <text size="xs">Report Details</text>
        <text size="xs">Notifications</text>
        <text size="xs">Profile</text>
      </box>
    </grid-item>
    <grid-item>
      <box border radius="md" padding={2} gap={2}>
        **Agent**
        <divider color="subtle"/>
        <text size="xs">Dashboard</text>
        <text size="xs">Service Reports</text>
        <text size="xs">Interventions</text>
        <text size="xs">Intervention Details</text>
        <text size="xs">Statistics</text>
        <text size="xs">Profile</text>
      </box>
    </grid-item>
    <grid-item>
      <box border radius="md" padding={2} gap={2}>
        **Admin**
        <divider color="subtle"/>
        <text size="xs">Dashboard</text>
        <text size="xs">All Reports</text>
        <text size="xs">Assignments</text>
        <text size="xs">Contestations</text>
        <text size="xs">Services</text>
        <text size="xs">Agents</text>
        <text size="xs">Zones</text>
        <text size="xs">Statistics</text>
      </box>
    </grid-item>
  </grid>
</box>

# 2. Public Navigation

| Current Page | Action | Destination |
|---|---|---|
| Public Map | Open report marker | Public Report Details |
| Public Map | Create report | Create Report Wizard |
| Public Map | Track anonymous report | Anonymous Tracking |
| Public Report Details | Back to map | Public Map |
| Public Report Details | Create report | Create Report Wizard |
| Create Report Wizard | Submit anonymously | Submission Confirmation |
| Create Report Wizard | Submit as Citizen | Submission Confirmation |
| Anonymous Tracking | Valid credentials | Tracked Report Details |
| Login | Successful authentication | Role Dashboard |
| Registration | Account created | Login أو account verification حسب السياسة |

**قرارات Navigation:**

- Public Map هي نقطة الدخول الأساسية للزائر.
- Login متاحة من الـ Public Navigation.
- Create Report ما تستوجبش Login بالضرورة، خاطر anonymous reporting جزء من المتطلبات.
- Anonymous Tracking عندها مدخل واضح في Public Navigation.
- Submission Confirmation هي Success State داخل Wizard، موش Screen مستقلة.
- ما نعملوش Public Profile ولا Public Notifications.

# 3. Citizen Navigation

<box border radius="lg" padding={3} gap={2}>
  **Citizen Sidebar**
  <list connector="solid" marker="none" gap={2}>
    <list-item marker={<icon name="layout-dashboard" color="secondary"/>}>**Dashboard**

      Overview + recent activity
    </list-item>
    <list-item marker={<icon name="file-text" color="secondary"/>}>**My Reports**

      All reports linked to account
    </list-item>
    <list-item marker={<icon name="map" color="secondary"/>}>**Public Map**

      Explore public reports
    </list-item>
    <list-item marker={<icon name="bell" color="secondary"/>}>**Notifications**

      Full notification center
    </list-item>
    <list-item marker={<icon name="user-round" color="secondary"/>}>**Profile**

      Personal information and settings
    </list-item>
  </list>
</box>

| Current Page | Action | Destination |
|---|---|---|
| Dashboard | View all reports | My Reports |
| Dashboard | Open recent report | Report Details |
| Dashboard | Create report | Create Report Wizard |
| My Reports | Open report | Report Details |
| Report Details | Back | My Reports أو source page |
| Report Details | Open notification | Notifications أو linked content |
| Notifications | Open report | Report Details |
| Profile | Logout | Login / Public Map |

### Citizen navigation rules

1. Report Details تتفتح بنفس الصفحة سواء دخللها من Dashboard، My Reports، أو Notification.
2. كي يرجع المستخدم، نحافظوا على الـ filters والـ pagination متاع My Reports.
3. Citizen ما يشوفش Reports متاع Citizens آخرين.
4. Anonymous Report ما تدخلش في My Reports إلا بعد عملية Link ناجحة.
5. Contestation تظهر فقط في Report Details وقت الحالة `RESOLU`.
6. Confirmation وComments وPhotos يبقاو Actions داخل Report Details، موش صفحات مستقلة.

# 4. Agent Navigation

<box border radius="lg" padding={3} gap={2}>
  **Agent Sidebar**
  <list connector="solid" marker="none" gap={2}>
    <list-item marker={<icon name="layout-dashboard" color="secondary"/>}>**Dashboard**

      Daily work overview
    </list-item>
    <list-item marker={<icon name="clipboard-list" color="secondary"/>}>**Service Reports**

      Reports assigned to own Service
    </list-item>
    <list-item marker={<icon name="calendar-days" color="secondary"/>}>**Interventions**

      List / Calendar
    </list-item>
    <list-item marker={<icon name="chart-no-axes-combined" color="secondary"/>}>**Service Statistics**

      Service-level performance
    </list-item>
    <list-item marker={<icon name="bell" color="secondary"/>}>**Notifications**</list-item>
    <list-item marker={<icon name="user-round" color="secondary"/>}>**Profile**</list-item>
  </list>
</box>

| Current Page | Action | Destination |
|---|---|---|
| Dashboard | Open assigned report | Report Details |
| Dashboard | Open upcoming intervention | Intervention Details |
| Service Reports | Open report | Report Details |
| Report Details | Open intervention | Intervention Details |
| Interventions | Select intervention | Intervention Details |
| Intervention Details | Open related report | Report Details |
| Notifications | Open related report | Report Details |
| Notifications | Open related intervention | Intervention Details |

### Agent navigation rules

- Agent ما عندوش All Reports.
- Agent ما عندوش Admin Validation Queue.
- Agent ما عندوش Assignments Management.
- Agent ما ينجمش يتنقّل لخدمة أخرى ويشوف بياناتها.
- كل Report Details تتفتح بصلاحيات Agent، يعني ما تظهرش Admin Actions.
- Intervention Details تتفتح كان إذا Agent عندو permission على التدخل المعني.

**ملاحظة:** الـ Service Statistics ما تتخلطش مع Global Statistics متاع Admin.

# 5. Administrator Navigation

<box border radius="lg" padding={3} gap={2}>
  **Admin Sidebar**
  <list connector="solid" marker="none" gap={2}>
    <list-item marker={<icon name="layout-dashboard" color="secondary"/>}>**Dashboard**</list-item>
    <list-item marker={<icon name="files" color="secondary"/>}>**All Reports**

      Includes Validation Queue tab
    </list-item>
    <list-item marker={<icon name="network" color="secondary"/>}>**Assignments**</list-item>
    <list-item marker={<icon name="scale" color="secondary"/>}>**Contestations**</list-item>
    <list-item marker={<icon name="building-2" color="secondary"/>}>**Services**</list-item>
    <list-item marker={<icon name="users" color="secondary"/>}>**Agents**</list-item>
    <list-item marker={<icon name="map-pinned" color="secondary"/>}>**Geographic Zones**</list-item>
    <list-item marker={<icon name="chart-no-axes-combined" color="secondary"/>}>**Global Statistics**</list-item>
    <list-item marker={<icon name="bell" color="secondary"/>}>**Notifications**</list-item>
    <list-item marker={<icon name="user-round" color="secondary"/>}>**Profile**</list-item>
  </list>
</box>

| Current Page | Action | Destination |
|---|---|---|
| Dashboard | Pending validation | All Reports → Validation tab |
| Dashboard | View all reports | All Reports |
| Dashboard | Open contestations | Contestations |
| All Reports | Open report | Report Details |
| Validation Queue | Open report | Report Details |
| Report Details | Manage assignment | Assignments |
| Report Details | Review contestation | Contestations |
| Assignments | Open report | Report Details |
| Contestations | Open related report | Report Details |
| Services | Manage competencies | Services → Competencies tab |
| Services | View geographic coverage | Services → Geographic Coverage tab |
| Agents | Open agent | Agent Details / Edit Dialog |
| Geographic Zones | Open zone | Zone Details / Edit Dialog |

### Admin navigation rules

- Validation Queue هي Tab داخل All Reports.
- Competencies هي Tab داخل Services.
- Geographic Coverage هي Tab داخل Services.
- Assignment History تظهر داخل Report Details وAssignments.
- Resolve Report Action تظهر داخل Report Details، حسب Business Rules.
- Mark Duplicate يفتح Dialog يطلب اختيار البلاغ الأصلي.
- Admin وحدو يشوف Actions متاع Validation، Priority، Resolution، Assignment، Contestation Decisions.

# 6. Authentication & Authorization Rules

هاذي أهم قواعد الحماية في الـ Navigation.

| Scenario | Expected Behavior |
|---|---|
| Visitor opens Citizen Dashboard | Redirect to Login |
| Visitor opens Admin page | Redirect to Login |
| Citizen opens Agent page | Access Denied |
| Citizen opens Admin page | Access Denied |
| Agent opens Admin page | Access Denied |
| Agent opens another Service report | Access Denied |
| Logged-in user opens Login | Redirect to own Dashboard |
| Session expired | Clear session and redirect to Login |
| User logs out | Clear session and return to Public Map |

**قاعدة مهمة:** إخفاء Sidebar item وحدو موش Security. الـ Backend لازم يعاود يتحقق من Role وOwnership في كل Request.

# 7. Navigation Behaviors المشتركة

نعتمدو القواعد هاذم في جميع الأدوار:

| Behavior | Decision |
|---|---|
| Sidebar | Expanded 256px / Collapsed 72px |
| Active menu | Highlight current page |
| Topbar | Page title + breadcrumbs + notification bell + profile |
| Back navigation | ترجع للصفحة السابقة مع الاحتفاظ بالـ filters |
| Direct URL | تتحقق من Authentication وRole |
| Invalid route | Not Found page |
| Unauthorized route | Access Denied page |
| Loading | Skeleton أو Loading State |
| API failure | Error State + Retry |
| Logout | Session cleared |
| Notification deep link | يفتح الـ linked report أو intervention |

## 8. Navigation Audit Findings

<box border radius="lg" padding={3} gap={3}>
  <row align="center" justify="between">
    **Findings**
    <badge color="warning">Needs backend / policy work</badge>
  </row>
  **1. Notification destinations**

  الـ Notification تنجم ترتبط بـ Report أو Intervention. يلزم الـ API يرجّع نوع الرابط وID متاعو، وإلا ما ننجموش نعملوا deep linking صحيح.

  <divider color="subtle"/>
  **2. Anonymous tracking navigation**

  يلزمنا نحددوا كيفاش يتفتح Report Details بعد التحقق من Reference وSecret Code، من غير ما يتسرّب Secret Code في الرابط أو الـ browser history.

  <divider color="subtle"/>
  **3. Admin Agent Details**

  في الـ Inventory السابق، Agents Management ما فيهاش Screen مستقلة لتفاصيل Agent. نختاروا حالياً **Agent Details كصفحة فرعية أو Drawer**، موش Screen رئيسية.

  <divider color="subtle"/>
  **4. Role redirects**

  Login يلزمها تعرف Role من بيانات موثوقة جاية من Backend، موش من اختيار المستخدم في Login Form.

  <divider color="subtle"/>
  **5. Shared Report Details**

  نفس الـ Screen structure مع Permissions مختلفة. ما نعملوش ثلاث نسخ منفصلة للمواطن والـ Agent والـ Admin.
</box>

# 9. Navigation Audit Result

<badge color="success">Structure defined</badge>

الهيكلة الحالية تعتمد:

- Public Navigation للزوار.
- 3 Role-based Sidebars.
- Shared Report Details.
- Shared Notifications Center.
- Shared Profile.
- Tabs وDialogs للعمليات الفرعية.
- Access control على مستوى Navigation والـ Backend.

مازلنا ما ثبّتناش الـ Navigation كـ final specification قبل ما نربطوها بالـ Data Contracts.

---

# المرحلة الثانية: Screen Data Specification

توا ننتقلوا لتحديد البيانات المطلوبة في كل Screen، قبل أي Design في Stitch.

باش نمشيوا Screen بـ Screen ونحدّدوا:

1. **Data Fields:** شنوّة يظهر بالضبط؟
2. **Data Source:** من أنهي Entity أو API؟
3. **Actions:** شنوّة ينجم يعمل المستخدم؟
4. **Validation:** شنوّة شروط الإدخال؟
5. **States:** Loading, Empty, Error, Success.
6. **Permissions:** شكون يشوف ويبدّل كل معلومة؟

نبدأوا بـ **Public Map + Public Report Details + Create Report Wizard**، وبعدها نكمّلوا باقي الـ Roles.

**Navigation Audit v1 مكتمل كتصميم وظيفي.** ما عملنا حتى تغيير في GitHub أو Database أو Stitch.

## You

abda

## ChatGPT

نبدأوا بالـ **Screen Data Specification**، ونخدموا أولاً الـ Public Space بالتفصيل. هنا باش نحدّدوا موش كان شنوّة يظهر في الشاشة، بل زادة الـ fields، مصدر البيانات، validation، permissions، والـ states.

باش نعتمدوا قاعدة مهمّة: **كل معلومة تظهر في UI لازم نعرفوا منين تجي، وكل Action لازم نعرفوا شنوّة الـ API اللي ينفّذها.** ما نرسموش واجهة فيها بيانات خيالية وبعد نكتشفوا اللي الـ Backend ما يعرفش يجيبها.

# Phase 2.1: Public Space

## 1. Public Map

<badge color="success">Screen Specification</badge>

<AsyncImage query="modern civic issue reporting public interactive city map interface light theme blue teal issue markers filter panel" aspectRatio="16:9" width="100%"/>

### 1.1 Purpose

خريطة عامة تمكّن أي Visitor أو Citizen من:

- اكتشاف المشاكل البلدية المقبولة.
- معرفة مكان كل مشكلة وحالتها.
- تصفية البلاغات حسب النوع والحالة والمنطقة.
- فتح التفاصيل العمومية.
- إنشاء Signalement جديد.

الخريطة ما تعرضش البلاغات اللي مازالت في انتظار Validation، ولا البلاغات المرفوضة أو المصنفة Duplicate.

### 1.2 Data Fields

| Field | Type | Display | Source |
|---|---|---|---|
| `id` | Long | داخلي | Signalement |
| `reference` | String | Reference | Signalement |
| `titre` | String | Marker popup | Signalement |
| `typeProbleme` | Enum | Category | Signalement |
| `latitude` | Decimal | Map position | Signalement |
| `longitude` | Decimal | Map position | Signalement |
| `adresse` | String | Address | Signalement |
| `statut` | Enum | Status badge | Signalement |
| `priorite` | Enum | Priority | Signalement |
| `dateCreation` | DateTime | Date | Signalement |
| `nombreConfirmations` | Integer | Optional indicator | Confirmation aggregate |

**ما يظهرش في Public Map:**
- اسم Citizen أو معلومات الاتصال.
- Secret Code.
- بيانات Authentication.
- تفاصيل داخلية أو ملاحظات إدارية.
- معلومات خاصة بالـ Assignment أو Agent.

### 1.3 Filters

| Filter | Values |
|---|---|
| Category | Pothole, Road Degradation, Damaged Sidewalk, Illegal Occupation, Obstructive Parking |
| Status | Validated, Assigned, Scheduled, In Progress, Resolved |
| Priority | حسب الأولويات المعتمدة |
| Date | Date range |
| Geographic Zone | Available zones |

Search يدعم:
- Reference.
- Title.
- Address.

### 1.4 Marker Behavior

- كل Marker يمثّل Signalement واحد.
- اللون وحده ما يكفيش، يلزم Icon أو Label للحالة.
- Click على Marker يفتح Map Popup.
- Click على `View Details` يفتح Public Report Details.
- Markers القريبة تنجم تتجمع في Cluster.
- Zoom وPan ما يبدلوش بيانات البلاغات.

### 1.5 Map Popup

| Field | Content |
|---|---|
| Title | Report title |
| Category | Problem type |
| Status | Current status |
| Date | Creation date |
| Address | Approximate/public address |
| Action | View Details |

### 1.6 Loading / Empty / Error

| State | Expected UI |
|---|---|
| Loading | Map skeleton + marker placeholders |
| Empty | No public reports in this area |
| No Filter Results | No reports match selected filters + Clear Filters |
| API Error | Could not load reports + Retry |
| Map Provider Error | Map unavailable + fallback list |

**قرار إضافي:** إذا الـ Map Provider ما يخدمش، ما نخليوش المستخدم قدّام شاشة فارغة. نعرضوا List View بديلة للبلاغات.

### 1.7 Backend Contract

Endpoint مطلوب:

`GET /api/public/signalements`

Query parameters مقترحة:

```text
?latitude=...
&longitude=...
&radius=...
&category=...
&status=...
&priority=...
&from=...
&to=...
&page=...
&size=...
```

Response مقترح:

```json
{
  "items": [
    {
      "id": 125,
      "reference": "CT-2026-00125",
      "titre": "Nid-de-poule sur la chaussée",
      "typeProbleme": "NID_DE_POULE",
      "latitude": 36.8,
      "longitude": 10.1,
      "adresse": "Example address",
      "statut": "EN_COURS_INTERVENTION",
      "priorite": "HAUTE",
      "dateCreation": "2026-12-10T10:30:00"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1
}
```

<text color="secondary" size="xs">هذا Contract مقترح للـ UI/API، موش Response موجود حالياً في المشروع.</text>

**Backend Status:** غير متوفر في baseline `test`. يلزم Public Listing API مع geographic filtering وpagination.

---

## 2. Public Report Details

<badge color="success">Screen Specification</badge>

<AsyncImage query="civic issue report detail public page issue description map location photos status timeline clean light interface" aspectRatio="16:9" width="100%"/>

### 2.1 Purpose

عرض التفاصيل اللي مسموح للعموم يشوفوها حول Signalement معيّن.

الـ Screen تتفتح من Public Map أو من رابط عام للبلاغ.

### 2.2 Data Fields

| Section | Fields |
|---|---|
| Header | Reference, Title, Category |
| Status | Current status, status date |
| Description | Public description |
| Location | Address, latitude, longitude, map |
| Priority | Public priority |
| Timeline | Public status changes |
| Photos | Publicly visible photos |
| Activity | Public confirmation count, if enabled |

### 2.3 Timeline Visibility

نعرضوا مراحل تطور البلاغ، لكن موش كل التفاصيل الداخلية.

مثلاً:

- Report submitted and validated.
- Assigned to municipal service.
- Intervention scheduled.
- Work in progress.
- Resolved.

ما نعرضوش:
- اسم الموظف المسؤول.
- Internal administrative comments.
- Private observations.
- Personal information.
- Internal technical identifiers.

### 2.4 Actions

| Action | Availability |
|---|---|
| Back to Map | Always |
| Create New Report | Always |
| Login | Always |
| Open Location in Map | If coordinates available |
| Confirm Persistence | No, public users must authenticate |

**قرار:** Public Report Details ما فيهاش Comment Form. التفاعل يتطلب Citizen authentication.

### 2.5 States

| State | Expected Behavior |
|---|---|
| Loading | Detail skeleton |
| Not Found | Report not found |
| Not Public | Report unavailable publicly |
| API Error | Retry |
| No Photos | Hide photos section |
| No Timeline | Display available public status only |

### 2.6 Backend Contract

Endpoint مطلوب:

`GET /api/public/signalements/{reference}`

الـ response يلزم يكون Public DTO مستقل، موش نفس DTO الداخلي متاع Signalement، لتفادي تسريب معلومات خاصة.

**Backend Status:** غير متوفر حالياً.

---

## 3. Create Report Wizard

<badge color="success">Screen Specification</badge>

<AsyncImage query="multi step civic issue reporting wizard form location picker map questionnaire photo upload review submission interface modern light UI" aspectRatio="16:9" width="100%"/>

هاذي أهم عملية في Public Space، خاطر منها يدخل Signalement جديد للـ system.

### 3.1 Wizard Structure

نعتمدوا 6 Steps:

<box border radius="lg" padding={3} gap={3}>
  <list connector="solid" marker="number" gap={3}>
    <list-item>
      **Problem Description**

      Title, description, category.
    </list-item>
    <list-item>
      **Location**

      Map location, GPS, address.
    </list-item>
    <list-item>
      **Questionnaire**

      Dynamic questions حسب Category.
    </list-item>
    <list-item>
      **Photos**

      Optional attachments.
    </list-item>
    <list-item>
      **Review**

      مراجعة جميع البيانات قبل الإرسال.
    </list-item>
    <list-item>
      **Submission Result**

      Success أو Error مع tracking information.
    </list-item>
  </list>
</box>

### 3.2 Step 1: Problem Description

| Field | Type | Required | Validation |
|---|---|---:|---|
| `titre` | Text | Yes | Trim, non-empty, maximum length |
| `description` | Textarea | Yes | Trim, non-empty, maximum length |
| `typeProbleme` | Select | Yes | Value from supported categories |

Categories المعتمدة:

1. Nid-de-poule.
2. Dégradation de chaussée.
3. Trottoir endommagé.
4. Occupation illégale du trottoir.
5. Stationnement gênant.

**UI behavior:**
- Category selection تنجم تبدّل الـ Questionnaire في Step 3.
- Description فيها character counter.
- ما نسمحوش بالمرور للـ Step التالي إذا الحقول Required ناقصة.

### 3.3 Step 2: Location

| Field | Type | Required | Validation |
|---|---|---:|---|
| `latitude` | Decimal | Yes | Valid geographic range |
| `longitude` | Decimal | Yes | Valid geographic range |
| `adresse` | String | Recommended | Address text |
| `idZoneManuelle` | Long | No | Valid existing zone |

**Location selection methods:**
- Click on map.
- Use current location (GPS).
- Search address.
- Adjust marker manually.

**Rules:**
- ما نسمحوش بإرسال Signalement من غير Coordinates.
- GPS permission إذا المستخدم رفضها، ينجم يختار الموقع يدوياً.
- إذا الـ GPS موش دقيق، المستخدم ينجم يصلح الـ Marker.
- Address ما يعوّضش Coordinates.

### 3.4 Step 3: Dynamic Questionnaire

الـ Questionnaire موش Form ثابتة. تتبدّل حسب `typeProbleme`.

**Data model المطلوب:**

| Field | Meaning |
|---|---|
| `idQuestion` | Question identifier |
| `libelle` | Question label |
| `typeReponse` | Text, Boolean, Single Choice, Multiple Choice, Number |
| `obligatoire` | Required / Optional |
| `options` | Available answers |
| `ordre` | Display order |
| `versionDefinition` | Questionnaire version |

**Behavior:**
- الـ Backend يبعث Definition active.
- الـ UI يعرض الأسئلة حسب ترتيبها.
- Required questions لازم تتجاوب.
- كل إجابة تتربط بـ Question ID.
- عند Submit، الـ Backend يحدد `versionDefinition` بنفسه.

**مهم:** ما نعملوش Questionnaire لكل Category كـ Screen منفصلة. هي Step ديناميكية داخل نفس Wizard.

### 3.5 Step 4: Photos

| Field | Type | Required |
|---|---|---:|
| File | Image | No |
| Category | Enum | Yes when uploaded |
| Description | String | Optional |
| Preview | Image | Display only |

**Validation:**
- Image formats المسموح بها تتحدد في Backend policy.
- Maximum file size حسب الـ API configuration.
- Reject unsupported files.
- Preview قبل الإرسال.
- Remove attachment قبل الإرسال.

**قرار:** الصور اختيارية، وما تمنعش إنشاء البلاغ إذا ما فماش صور.

**Gap تقني مهم:** حالياً الـ creation endpoint يقبل البلاغ من غير attachments، ورفع الملفات يتطلب Bearer authentication. لذلك anonymous photo upload مازال موش مدعوم في الـ baseline. يلزم نقرّروا حل تقني قبل implementation النهائي.

### 3.6 Step 5: Review

نعرضوا Summary للبيانات قبل Submit:

| Section | Preview |
|---|---|
| Problem | Title, Description, Category |
| Location | Map, Address |
| Questionnaire | Questions + Answers |
| Photos | Selected photo thumbnails |
| Submission Mode | Anonymous / Authenticated |

Actions:
- Edit Description.
- Edit Location.
- Edit Questionnaire.
- Remove Photo.
- Submit Report.

### 3.7 Step 6: Submission Result

**Success State:**

في حالة النجاح:

- Confirmation message.
- Signalement Reference.
- Creation date.
- Tracking instructions.

إذا Anonymous:
- Secret Code يظهر للمستخدم مرة واحدة.
- المستخدم يلزم يحتفظ بيه.
- ما نخزنوش Secret Code في UI logs أو URLs.

إذا Authenticated:
- زر `View My Report`.
- زر `Back to Dashboard`.

**Failure State:**
- Error message واضح.
- ما نعاودوش إرسال نفس العملية كأنها عملية جديدة.
- نستعملوا `idOperation` باش نحافظوا على Idempotency.

### 3.8 Existing Backend Contract

الـ endpoint الموجود:

`POST /api/signalements/creation`

الـ DTO الحالي يحتوي:

| Field | Status |
|---|---|
| `idOperation` | Existing |
| `titre` | Existing |
| `description` | Existing |
| `typeProbleme` | Existing |
| `latitude` | Existing |
| `longitude` | Existing |
| `adresse` | Existing |
| `idZoneManuelle` | Existing |
| `creeAnonymement` | Existing |
| `codeSuivi` | Existing |
| `reponsesQuestionnaire` | Existing |

الـ Backend يحدد active questionnaire version من جهتو.

**Endpoints ناقصة:**
- GET active questionnaire definition.
- Anonymous attachment upload.
- Anonymous tracking verification.

<text color="secondary" size="xs">الحقول والـ endpoint أعلاه مبنيين على implementation الموجود في baseline `test`، أما الـ wizard behavior فهو specification للـ UI.</text>

---

## 4. Anonymous Tracking

<badge color="success">Screen Specification</badge>

<AsyncImage query="anonymous civic complaint tracking lookup form reference number secret access code status timeline interface" aspectRatio="16:9" width="100%"/>

### 4.1 Purpose

تمكين Visitor من متابعة Signalement أنشأه anonymous من غير حساب.

### 4.2 Input Fields

| Field | Type | Required |
|---|---|---:|
| `reference` | Text | Yes |
| `codeSuivi` | Password / Masked input | Yes |

**Validation:**
- Reference format صحيح.
- Secret Code موش فارغ.
- ما نعرضوش إذا Reference موجودة ولا لا قبل التحقق من الكود، لتفادي كشف بيانات البلاغات.

### 4.3 Tracking Result

| Section | Data |
|---|---|
| Header | Reference, title |
| Status | Current status |
| Timeline | Public status history |
| Description | Report description |
| Location | Public location |
| Photos | Publicly available photos |

### 4.4 Actions

- Verify Tracking Information.
- View Public Details.
- Login.
- Link Report to Account (بعد authentication والتحقق).

### 4.5 Security Rules

- ما نحطوش Secret Code في URL.
- ما نخزّنوش Secret Code في Local Storage.
- Error message موحّد للـ invalid reference/code.
- Rate limiting على محاولات التحقق.
- Secret Code يتخزّن hashed في Backend.
- ما نظهروش معلومات صاحب البلاغ.

### 4.6 Backend Contract

Endpoint مطلوب:

`POST /api/public/signalements/tracking`

Request مقترح:

```json
{
  "reference": "CT-2026-00125",
  "codeSuivi": "user-entered-secret"
}
```

Response يحتوي Public Tracking DTO فقط.

**Backend Status:** غير موجود حالياً.

---

## 5. Public Navigation Data Dependencies

| Screen | Required API | Current `test` |
|---|---|---|
| Public Map | Public listing + geographic filters | Missing |
| Public Report Details | Public report detail | Missing |
| Create Report | POST creation | Available |
| Questionnaire | GET active definition | Missing |
| Photo Upload | Upload attachments | Authenticated only |
| Anonymous Tracking | Verify reference + code | Missing |
| Login | Authentication | Available |
| Registration | Create citizen account | Missing |

# 6. Public Space: Final Screen States

باش نوحّدوا الـ behavior بين الشاشات، نعتمدوا State Model مشترك:

| State | UI Behavior |
|---|---|
| Initial | Normal screen |
| Loading | Skeleton / spinner |
| Success | Display data |
| Empty | Explanation + useful action |
| Validation Error | Error next to field |
| API Error | Error message + Retry |
| Unauthorized | Redirect to Login |
| Not Found | Not Found state |
| Offline | Connection warning |

## 7. Public Space Decisions Summary

<box border radius="lg" padding={3} gap={2}>
  <row align="center" justify="between">
    **Public Space**
    <badge color="success">Specification completed</badge>
  </row>
  | Screen | Specification |
  |---|---|
  | Public Map | Defined |
  | Public Report Details | Defined |
  | Create Report Wizard | Defined |
  | Anonymous Tracking | Defined |
  | Login | Basic specification already defined |
  | Registration | Basic specification already defined |
  <divider color="subtle"/>
  **Important unresolved technical gaps**
  - Public reports listing and detail endpoints.
  - Active questionnaire definition endpoint.
  - Anonymous attachment upload.
  - Anonymous tracking endpoint.
  - Citizen registration endpoint.
</box>

المتطلبات المتعلقة بالخريطة العمومية، البلاغات المجهولة، الصور، والـ Questionnaire مستندة إلى Cahier de conception، مع فصلها عن الـ API capabilities الموجودة فعلياً. <FileCite ref_id="turn36file1"/> <FileCite ref_id="turn36file2"/>

---

# 8. Next: Citizen Data Specification

المرحلة الجاية باش تكون:

1. Citizen Dashboard.
2. My Reports.
3. Report Details (Citizen permissions).
4. Notifications Center.
5. Profile.

وبعدها Agent وAdmin، بنفس مستوى التفاصيل.

**مازلنا في مرحلة conception.** لا Stitch prompts، لا JavaFX UI implementation، ولا تغييرات في Repository.

## You

abda lmar7la jaya w 9oli l 7ajet eli na9sin api bch ta3mlhom maw?

## ChatGPT

إي، الـ APIs الناقصة باش نعملولهم implementation زادة، موش باش نخليوهم مجرّد قائمة نقائص.

أما الترتيب الصحيح هو:

1. نكمّلوا **Screen Data Specification** لكل الـ Roles.
2. نخرّجوا **API Gap List** كاملة، فيها كل Endpoint ناقص والـ Request/Response والـ permissions والـ validation.
3. نراجعوا الـ API Contracts مع الـ UML والـ Business Rules.
4. نبدأوا Backend implementation على Feature Branch جديدة من آخر `test`.
5. نعملوا Tests وCI، وبعدها نراجعوا كل API قبل ما نربطوها بالـ JavaFX.

ما نمسّوش `main`، وما نعملوش commits مباشرة على `test`. وما نبدلوش قاعدة البيانات المحلية من غير موافقتك.

توا نكملوا Citizen Space.

# Phase 2.2: Citizen Data Specification

## 1. Citizen Dashboard

<badge color="success">Screen مستقلة</badge>

<AsyncImage query="modern civic citizen dashboard report tracking clean light UI navy sidebar blue teal cards recent activity" aspectRatio="16:9" width="100%"/>

### 1.1 Purpose

تعطي المواطن نظرة سريعة على البلاغات والنشاط متاعو، وتسهّل عليه الوصول للعمليات المتكررة.

### 1.2 Dashboard Data

| Data | Type | Description |
|---|---|---|
| `totalReports` | Integer | مجموع البلاغات المرتبطة بالحساب |
| `pendingValidation` | Integer | بلاغات في انتظار Validation |
| `activeReports` | Integer | بلاغات مازالت قيد المعالجة |
| `resolvedReports` | Integer | بلاغات محلولة |
| `rejectedReports` | Integer | بلاغات مرفوضة |
| `recentReports` | List | آخر البلاغات |
| `recentNotifications` | List | آخر الإشعارات |
| `recentActivity` | List | آخر التغييرات المهمة |

### 1.3 Recent Reports

كل Card تعرض:

- Reference.
- Title.
- Category.
- Status.
- Priority.
- Creation date.
- Last update date.

### 1.4 Actions

| Action | Destination |
|---|---|
| Create Report | Create Report Wizard |
| View All Reports | My Reports |
| Open Report | Report Details |
| View Notifications | Notifications Center |
| View Profile | Profile |

### 1.5 States

| State | Behavior |
|---|---|
| First Login | Welcome + Create First Report |
| No Reports | Empty state |
| Loading | Dashboard skeleton |
| API Error | Retry |
| Partial Data | عرض المعلومات المتوفرة مع warning عند فشل جزء من البيانات |

### 1.6 API Contract مطلوب

`GET /api/citizens/me/dashboard`

Response مقترح:

```json
{
  "totalReports": 12,
  "pendingValidation": 2,
  "activeReports": 6,
  "resolvedReports": 3,
  "rejectedReports": 1,
  "recentReports": [],
  "recentNotifications": []
}
```

**Status:** Missing في baseline `test`.

---

## 2. My Reports

<badge color="success">Screen مستقلة</badge>

<AsyncImage query="citizen personal reports list dashboard table cards status filters search clean modern civic app interface" aspectRatio="16:9" width="100%"/>

### 2.1 Purpose

المواطن يشوف جميع البلاغات اللي عندو الحق يوصللها، ويتابع كل واحد وحدو.

### 2.2 Data Fields

| Field | Type | Required |
|---|---|---|
| `id` | Long | Yes |
| `reference` | String | Yes |
| `titre` | String | Yes |
| `typeProbleme` | Enum | Yes |
| `statut` | Enum | Yes |
| `priorite` | Enum | Yes |
| `dateCreation` | DateTime | Yes |
| `dateDerniereModification` | DateTime | Yes |
| `adresse` | String | Yes |
| `nombreCommentaires` | Integer | Optional |
| `nombreConfirmations` | Integer | Optional |

### 2.3 Filters

- Status.
- Category.
- Priority.
- Creation date.
- Geographic zone.

Search:
- Reference.
- Title.
- Address.

Sorting:
- Most recent.
- Oldest.
- Last updated.
- Priority.

### 2.4 Anonymous Reports Linking

إذا Citizen يحب يربط Anonymous Report:

1. يفتح Link Anonymous Report.
2. يدخل Reference.
3. يدخل Secret Code.
4. Backend يتحقق من ملكية الوصول.
5. Backend يربط البلاغ بالحساب.
6. البلاغ يظهر في My Reports.

**مهم:** ما نسمحوش بربط البلاغ بمجرد معرفة Reference. يلزم Secret Code verification.

### 2.5 Pagination

نعتمدوا pagination server-side:

- Default page size: 10.
- Options: 10 / 20 / 50.
- Backend يرجّع total elements.
- Filters تتطبّق في Backend، موش على البيانات الموجودة في الصفحة الحالية فقط.

### 2.6 API Contracts مطلوبة

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/citizens/me/signalements` | List citizen reports |
| POST | `/api/citizens/me/signalements/link` | Link anonymous report |

Example query:

```text
GET /api/citizens/me/signalements
    ?status=EN_COURS_INTERVENTION
    &category=NID_DE_POULE
    &page=0
    &size=10
    &sort=dateCreation,desc
```

**Status:** الاثنين Missing في baseline `test`.

---

## 3. Report Details: Citizen View

<badge color="success">Shared Screen with role-specific permissions</badge>

<AsyncImage query="citizen issue report detail interface timeline comments photos confirmation action buttons civic platform" aspectRatio="16:9" width="100%"/>

هنا نركّزوا على Citizen View فقط. الهيكل الأساسي مشترك، لكن Citizen ما يشوفش Internal Admin/Agent data.

### 3.1 Main Information

| Section | Fields |
|---|---|
| Header | Reference, title, status, priority |
| Description | Description, category |
| Location | Address, coordinates, map |
| Dates | Creation, last modification |
| Photos | Public and citizen-accessible photos |
| Status History | Status, date, public explanation |
| Comments | Author display name, content, date |
| Confirmations | Active count, own confirmation state |
| Interventions | Public summary of intervention |

### 3.2 Citizen Permissions

| Action | Condition |
|---|---|
| Add Comment | Report accessible to citizen |
| Edit Own Comment | Only own comment, subject to modification rules |
| Delete Own Comment | Subject to project rules |
| Add Photo | Report accessible and eligible for additional photos |
| Confirm Persistence | Report not RESOLU, REJETE or DOUBLON |
| Withdraw Confirmation | Own active confirmation exists |
| Contest Resolution | Status = RESOLU |
| Link Report | Anonymous report not already linked |

### 3.3 Comments

Fields:

| Field | Type |
|---|---|
| `id` | Long |
| `idSignalement` | Long |
| `idAuteur` | Long |
| `contenu` | String |
| `dateCreation` | DateTime |
| `dateModification` | DateTime |

UI:
- Comment list.
- Add comment form.
- Edit own comment.
- Display modification date if edited.

**قرار:** ما نعملوش separate Comments Screen. Comments section داخل Report Details.

### 3.4 Confirmations

Fields:

| Field | Type |
|---|---|
| `id` | Long |
| `idCitoyen` | Long |
| `idSignalement` | Long |
| `dateConfirmation` | DateTime |
| `dateRetrait` | DateTime nullable |

UI behavior:
- Button `Confirmer que le problème persiste`.
- إذا عندو Confirmation active، تتبدل إلى `Retirer ma confirmation`.
- تعرض active confirmations count.
- Withdrawn confirmations ما تتفسخش من التاريخ.

### 3.5 Contestation

تظهر كان وقت `RESOLU`.

Fields:
- Reason.
- Description / justification.
- Optional supporting photos.
- Submission date.
- Decision status.

بعد الإرسال:
- الحالة `EN_ATTENTE`.
- Citizen يشوف حالة الاعتراض.
- ما ينجمش يعمل Contestation ثانية pending على نفس Signalement.

### 3.6 APIs Required

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/signalements/{id}` | Report details |
| GET | `/api/signalements/{id}/historique` | Status history |
| GET | `/api/signalements/{id}/commentaires` | List comments |
| POST | `/api/signalements/{id}/commentaires` | Add comment |
| PATCH | `/api/commentaires/{id}` | Edit own comment |
| DELETE | `/api/commentaires/{id}` | Delete own comment |
| POST | `/api/signalements/{id}/confirmations` | Confirm persistence |
| DELETE | `/api/signalements/{id}/confirmations/me` | Withdraw own confirmation |
| POST | `/api/signalements/{id}/contestations` | Create contestation |
| GET | `/api/signalements/{id}/contestations/me` | Own contestation status |

**Status:** هاذم Missing في baseline `test`. المسارات المقترحة، موش endpoints موجودة.

---

## 4. Notifications Center

<badge color="success">Shared Screen</badge>

<AsyncImage query="modern notification center dashboard notification list unread read tabs civic application clean interface" aspectRatio="16:9" width="100%"/>

### 4.1 Data Fields

| Field | Type |
|---|---|
| `id` | Long |
| `titre` | String |
| `message` | String |
| `dateCreation` | DateTime |
| `estLue` | Boolean |
| `typeNotification` | Enum |
| `typeEntiteLiee` | Enum nullable |
| `idEntiteLiee` | Long nullable |

### 4.2 Actions

- View All.
- View Unread.
- Open Related Report.
- Open Related Intervention.
- Mark as Read.
- Mark All as Read.

### 4.3 API Gap

الموجود حالياً:
- `GET /api/notifications`
- `GET /api/notifications/unread`

الناقص:
- `PATCH /api/notifications/{id}/read`
- `PATCH /api/notifications/read-all`

**قرار:** فتح Notification ما يلزمش بالضرورة يعلّمها كمقروءة إلا إذا اعتمدنا هذا behavior صراحة. نعتمدوا حالياً زر Mark as Read واضح، ونحدّث الحالة بعد نجاح API.

---

## 5. Profile

<badge color="success">Shared Screen</badge>

<AsyncImage query="modern user account profile settings page personal information security notification preferences clean light dashboard" aspectRatio="16:9" width="100%"/>

### 5.1 Personal Information

| Field | Type | Editable |
|---|---|---|
| `id` | Long | No |
| `nom` | String | Yes |
| `prenom` | String | Yes |
| `email` | String | حسب سياسة تغيير البريد |
| `telephone` | String | Yes |
| `dateCreationCompte` | DateTime | No |

### 5.2 Security

- Current password.
- New password.
- Confirm new password.

Rules:
- Current password verification.
- New password policy.
- Confirmation must match.
- Password never returned in API response.

### 5.3 Notification Preferences

| Preference | Type |
|---|---|
| In-app | Boolean |
| Email | Boolean |
| SMS | Boolean |

الـ notification preferences تتطبّق على القنوات اللي تنجم تتعطّل حسب سياسة المشروع. In-app notification تبقى جزء من النظام، ونتفاداو تعطيل الإشعارات الضرورية للأمان.

### 5.4 APIs Required

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/users/me` | Get profile |
| PATCH | `/api/users/me` | Update personal information |
| POST | `/api/users/me/password` | Change password |
| GET | `/api/users/me/notification-preferences` | Get preferences |
| PATCH | `/api/users/me/notification-preferences` | Update preferences |

**Status:** Missing في baseline `test`. تسجيل الدخول موجود، أما `GET /api/auth/me` موجود في feature branch متاع JavaFX، موش في baseline `test`.

---

# 6. Citizen API Gap Register

هنا نجمعوا الـ APIs اللي اكتشفناهم في Citizen Space.

<box border radius="lg" padding={3} gap={3}>
  <title size="xl" color="default" tabularNums>17</title>
  **Proposed API operations**
  <text color="secondary" size="xs">العدد أولي، محسوب حسب العمليات المقترحة في الـ contracts أعلاه، موش عدد ملفات Java ولا عدد Services.</text>
  <divider color="subtle"/>
  **Citizen Dashboard & Reports**
  - Dashboard aggregation: 1
  - List reports: 1
  - Link anonymous report: 1

  **Report interactions**
  - Report details: 1
  - Status history: 1
  - Comments: 4
  - Confirmations: 2
  - Contestations: 2

  **Notifications**
  - Mark one as read: 1
  - Mark all as read: 1

  **Profile**
  - Get profile: 1
  - Update profile: 1
  - Change password: 1
  - Read preferences: 1
  - Update preferences: 1
</box>

ملاحظة: بعض العمليات تنجم تتجمع في API واحدة حسب architecture، والعدد النهائي ما نثبّتوه كان بعد مراجعة الـ Services والـ DAOs والـ DTOs الموجودة.

# 7. هل باش نعملوا الـ APIs هاذم فعلاً؟

إي. والـ implementation باش يكون منظم:

| Phase | Work |
|---|---|
| 1 | Complete Screen Specifications |
| 2 | Complete API Gap Register |
| 3 | Audit existing Services / DAO methods |
| 4 | Define HTTP DTOs and route contracts |
| 5 | Implement missing HTTP routes |
| 6 | Implement missing business logic where necessary |
| 7 | DAO / Database changes only when justified |
| 8 | Integration Tests + CI |
| 9 | Connect JavaFX client |

**ما باش نعملوش Endpoint لمجرّد أنه ظاهر في جدول.** قبل كل API نتحققوا إذا الـ Service والـ DAO يدعموا العملية، وإذا القاعدة موجودة في MySQL، وإذا العملية تحتاج Transaction أو Authorization خاص.

## 8. Checkpoint

<badge color="success">Citizen Specification v1 completed</badge>

- Dashboard: Defined.
- My Reports: Defined.
- Report Details: Defined.
- Notifications: Defined.
- Profile: Defined.
- API gaps: Identified.
- No GitHub modifications.
- No database modifications.
- No Stitch prompts.

المرحلة القادمة: **Agent Data Specification**، وبعدها Administrator. وقت نكملوا الثلاثة، نعملوا Master API Register موحّد ونراجعوا التكرارات والـ dependencies قبل ما نبدأوا التنفيذ.

## You

abda

## ChatGPT

نبدأو بـ **Agent Data Specification v1** متاع CiviTrack.

الـ Agent عندو صلاحيات محدودة بالـ Service متاعو: يشوف الـ Signalements المعيّنين للـ Service، يتابع الـ Interventions، ويسجّل الأشغال والنتائج. نقطة أساسية: كي يكمّل التدخّل، الـ Signalement ما يتبدّلش وحدو إلى `RESOLU`، القرار النهائي يبقى عند الـ Administrateur.

باش نحدّد الـ data والـ APIs على أساس الـ cahier de conception والـ UML، موش على أساس تخمينات في الواجهة.

## 1. قواعد صلاحيات الـ Agent

حسب الـ cahier de conception:

- كل Agent تابع لـ **Service واحد فقط**.
- ما يشوف كان الـ Signalements التابعة للـ Service متاعو.
- كل Intervention مرتبطة بـ Affectation وبـ Agent مسؤول تابع لنفس الـ Service.
- ينجم يبرمج، يبدأ، ينهي، يأجّل أو يلغي Intervention.
- يسجّل الأشغال المنجزة، الملاحظات، والصور قبل/بعد التدخّل.
- ينجم يشوف تاريخ الـ Interventions وإحصائيات الـ Service.

هاذم موش مجرد شروط في الـ UI. الـ Backend لازم يفرضهم في كل Request، حتى لو المستخدم بدّل URL ولا بعث HTTP Request بيده. <FileCite ref_id="turn0file4" />

## 2. شاشات فضاء الـ Agent

نعتمدو 5 صفحات رئيسية، مع استعمال الـ Report Details المشتركة والـ Profile والـ Notifications الموجودين في بقية الأدوار.

| الصفحة | المحتوى الأساسي | علاش صفحة مستقلة؟ |
|---|---|---|
| Agent Dashboard | ملخّص الخدمة والتدخّلات | نقطة دخول ومتابعة سريعة |
| Service Reports | Signalements التابعة للـ Service | بحث، filters، وفرز |
| Report Details | تفاصيل Signalement | نفس الصفحة المشتركة مع صلاحيات Agent |
| Interventions | قائمة التدخّلات | متابعة وجدولة العمليات |
| Intervention Details | تفاصيل وتحديث التدخّل | Workflow فيه مراحل وإجراءات متعددة |
| Service Statistics | إحصائيات الخدمة | تحليل الأداء والنتائج |

**Notifications** و **Profile** يبقاو Shared Screens، موش صفحات خاصة بالـ Agent.

## 3. Agent Dashboard

### البيانات المطلوبة

- `agent`: الاسم، اللقب، الدور.
- `service`: المعرّف والاسم.
- `reportsAssigned`: عدد الـ Signalements المسندة للـ Service.
- `reportsAwaitingIntervention`: المقبولة واللي تستنّى في تدخّل.
- `interventionsScheduled`: التدخّلات المبرمجة.
- `interventionsInProgress`: التدخّلات الجارية.
- `interventionsPostponed`: التدخّلات المؤجلة.
- `interventionsCompleted`: التدخّلات المكتملة.
- `upcomingInterventions`: أقرب التدخّلات.
- `recentlyUpdatedReports`: آخر Signalements تبدّلت معلوماتها.

### Actions

- فتح قائمة Signalements.
- فتح تفاصيل Signalement.
- فتح Intervention.
- بدء أو متابعة Intervention حسب حالتها.
- الوصول إلى إحصائيات الـ Service.

### API مقترح

`GET /api/agents/me/dashboard`

<badge color="warning">ناقص في test</badge>

الـ Dashboard لازم يعتمد على aggregation من الـ Backend، موش JavaFX يعمل عدة queries ويحسب الأرقام وحدو.

## 4. Service Reports

هاذي الصفحة تجمع الـ Signalements اللي تابعين للـ Service متاع الـ Agent.

### Data المطلوبة لكل Signalement

| Field | الاستعمال |
|---|---|
| `id` | المعرّف الداخلي |
| `reference` | Reference واضحة للمستخدم |
| `titre` | عنوان المشكلة |
| `typeProbleme` | نوع المشكلة |
| `statut` | الحالة الحالية |
| `priorite` | الأولوية النهائية |
| `dateCreation` | تاريخ التصريح |
| `dateAffectation` | تاريخ الإسناد للـ Service |
| `adresse` | مكان المشكلة |
| `zone` | المنطقة الجغرافية |
| `activeIntervention` | هل توجد Intervention نشطة؟ |
| `lastUpdatedAt` | آخر تحديث |

### Filters و Search

- حسب Statut.
- حسب Priorité.
- حسب Type de problème.
- حسب Zone géographique.
- حسب تاريخ الإسناد.
- Search بالـ Reference أو العنوان أو العنوان الجغرافي.
- Sort حسب الأولوية، تاريخ الإسناد، وآخر تحديث.

Pagination تكون Server-side، والـ default هو 10 عناصر.

### API مقترح

`GET /api/agents/me/signalements`

Query parameters:

```text
?page=0&size=10
&statut=VALIDE
&priorite=HAUTE
&typeProbleme=NID_DE_POULE
&zoneId=12
&search=...
&sort=dateAffectation,desc
```

<badge color="warning">ناقص في test</badge>

الـ Backend يستخرج `agentId` و`serviceId` من الـ Session. ما نقبلوش `serviceId` من الـ Client كوسيلة لتحديد الصلاحيات، وإلا كل Agent ينجم يبدّل الرقم ويشوف خدمة غيرو. البشر اخترعوا الـ authorization لسبب ما.

## 5. Report Details من منظور Agent

نستعملو نفس بنية صفحة Report Details اللي حددناها للـ Citizen، لكن نزيدو معلومات وأفعال خاصة بالـ Agent.

### Sections

1. **Informations générales:** العنوان، الوصف، النوع، الحالة، الأولوية.
2. **Localisation:** العنوان، المنطقة، Map.
3. **Pièces jointes:** الصور والملفات مع تاريخ الرفع والتصنيف.
4. **Historique:** تغييرات الحالة والإسنادات.
5. **Affectation:** الـ Service الحالي والـ Agent المسؤول.
6. **Interventions:** التدخّلات السابقة والحالية.
7. **Observations:** ملاحظات مرتبطة بالمعالجة.

### صلاحيات Agent

- Consultation des détails.
- Consultation de l'historique.
- Consultation des pièces jointes.
- فتح Intervention مرتبطة بالـ Signalement.
- إضافة صور مرتبطة بالتدخّل.
- تسجيل الملاحظات والأشغال.

ما عندوش صلاحية:
- Valider أو rejeter Signalement.
- تغيير Priorité النهائية.
- نقل Signalement إلى Service آخر.
- اتخاذ قرار `RESOLU`.

### API

`GET /api/signalements/{id}`

`GET /api/signalements/{id}/historique`

`GET /api/signalements/{id}/interventions`

هاذم الكل **ناقصين في baseline `test`** حسب الـ HTTP routes اللي راجعناهم.

## 6. Interventions

هاذي الصفحة تجمع التدخّلات التابعة للـ Service.

### Data المطلوبة

| Field | الوصف |
|---|---|
| `id` | Intervention ID |
| `signalementId` | Signalement المرتبط |
| `signalementReference` | Reference |
| `signalementTitre` | عنوان المشكلة |
| `agentResponsableId` | Agent المسؤول |
| `dateProgrammation` | تاريخ التدخّل |
| `dateDebutPrevue` | بداية التدخّل المبرمجة |
| `dateFinPrevue` | النهاية المتوقعة |
| `dateDebutReelle` | البداية الفعلية |
| `dateFinReelle` | النهاية الفعلية |
| `statut` | حالة التدخّل |
| `motifReport` | سبب التأجيل |
| `motifAnnulation` | سبب الإلغاء |
| `travauxRealises` | الأشغال المنجزة |
| `observations` | الملاحظات |

### Filters

- À programmer / Programmées.
- En cours.
- Terminées.
- Reportées.
- Annulées.
- حسب الفترة الزمنية.
- حسب Agent المسؤول.

### API مقترح

- `GET /api/agents/me/interventions`
- `GET /api/interventions/{id}`

<badge color="warning">ناقص في test</badge>

## 7. Intervention Details

هنا الـ Agent يخدم على التدخّل نفسه.

### Workflow

<list connector="solid" marker="number" gap={2}>
  <list-item>
    **Programmer**

    يختار التاريخ، الوقت، والـ Signalement المرتبط.
  </list-item>
  <list-item>
    **Démarrer**

    يسجّل تاريخ ووقت البداية الفعلية.
  </list-item>
  <list-item>
    **Enregistrer les travaux**

    يكتب الأشغال المنجزة والملاحظات، وينجم يضيف صور.
  </list-item>
  <list-item>
    **Terminer**

    يسجّل وقت النهاية والنتيجة والملاحظات.
  </list-item>
  <list-item>
    **Reporter ou annuler**

    التأجيل يستوجب سبب، وتاريخ جديد أو تصريح واضح بعدم تحديد تاريخ جديد. الإلغاء يسجّل السبب.
  </list-item>
</list>

### قواعد مهمة

- الـ Agent المسؤول لازم يكون تابع للـ Service المرتبط بالـ Affectation.
- ما ينجمش Agent من Service آخر يتصرّف في التدخّل.
- صور قبل وبعد التدخّل تكون مصنّفة حسب النوع.
- التأجيل يسجّل في الـ History، والمواطن يتلقى Notification.
- إنهاء التدخّل ما يبدّلش حالة الـ Signalement إلى `RESOLU`. <FileCite ref_id="turn0file4" />

### APIs مقترحة

| Method | Endpoint | الوظيفة |
|---|---|---|
| GET | `/api/interventions/{id}` | تفاصيل التدخّل |
| GET | `/api/interventions/{id}/historique` | تاريخ التدخّل |
| POST | `/api/signalements/{id}/interventions` | برمجة تدخّل |
| POST | `/api/interventions/{id}/start` | بداية التدخّل |
| POST | `/api/interventions/{id}/complete` | إنهاء التدخّل |
| POST | `/api/interventions/{id}/postpone` | تأجيل |
| POST | `/api/interventions/{id}/cancel` | إلغاء |
| PATCH | `/api/interventions/{id}/work-report` | تحديث الأشغال والملاحظات |

<badge color="warning">العمليات الكل ناقصة في test</badge>

هاذم endpoints مقترحين، موش routes موجودة حاليًا. قبل التنفيذ نراجعو `InterventionService` والـ DAO باش ما نعاودوش نكتبوا business logic موجودة أصلًا.

## 8. Service Statistics

الـ Agent يشوف إحصائيات الـ Service متاعو فقط.

### مؤشرات مقترحة

- عدد Signalements المسندة.
- عدد Signalements حسب الحالة.
- عدد التدخّلات حسب الحالة.
- عدد التدخّلات المكتملة.
- عدد التدخّلات المؤجلة والملغاة.
- متوسط مدة التدخّل.
- عدد التدخّلات حسب الفترة الزمنية.
- توزيع Signalements حسب نوع المشكلة.

نقترح Filters زمنية: آخر 7 أيام، آخر 30 يوم، آخر 3 أشهر، وفترة مخصصة.

### API

`GET /api/agents/me/statistics`

Parameters:

```text
?period=LAST_30_DAYS
```

<badge color="warning">ناقص في test</badge>

ما نعرضوش classement بين Agents في النسخة الأولى. موش مطلوب في الـ cahier، وينجم يخلق مقارنة غير عادلة بين Agents عندهم أحجام وتعقيدات خدمة مختلفة.

## 9. Notifications و Profile

### Notifications

نستعملو نفس Notifications Center المشتركة.

الـ Agent يتلقى إشعارات مرتبطة بـ:
- إسناد Signalement جديد للـ Service.
- برمجة أو تغيير موعد Intervention.
- تأجيل أو إلغاء Intervention.
- تغييرات مهمة في Signalement تابع للـ Service.

الـ APIs الموجودة في `test`:

- `GET /api/notifications`
- `GET /api/notifications/unread`

أما تحديد Notification كمقروءة، ما زال ما لقينالوش API.

### Profile

نستعملو نفس Profile Screen المشتركة.

المعلومات:
- Nom و Prénom.
- Email.
- Téléphone.
- Service d'appartenance.
- تاريخ إنشاء الحساب.

الـ Agent ما يبدّلش الـ Service متاعو من Profile. إدارة انتماء Agent للـ Service من اختصاص Admin.

---

## 10. Agent API Gap Register v1

هاذي قائمة العمليات اللي نحتاجوها، قبل إزالة التكرار مع الـ Public والـ Citizen APIs.

| المجال | API المقترح | الحالة في `test` |
|---|---|---|
| Dashboard | `GET /api/agents/me/dashboard` | ناقص |
| Signalements | `GET /api/agents/me/signalements` | ناقص |
| Report Details | `GET /api/signalements/{id}` | ناقص |
| Report History | `GET /api/signalements/{id}/historique` | ناقص |
| Report Interventions | `GET /api/signalements/{id}/interventions` | ناقص |
| Interventions List | `GET /api/agents/me/interventions` | ناقص |
| Intervention Details | `GET /api/interventions/{id}` | ناقص |
| Intervention History | `GET /api/interventions/{id}/historique` | ناقص |
| Schedule | `POST /api/signalements/{id}/interventions` | ناقص |
| Start | `POST /api/interventions/{id}/start` | ناقص |
| Complete | `POST /api/interventions/{id}/complete` | ناقص |
| Postpone | `POST /api/interventions/{id}/postpone` | ناقص |
| Cancel | `POST /api/interventions/{id}/cancel` | ناقص |
| Work Report | `PATCH /api/interventions/{id}/work-report` | ناقص |
| Statistics | `GET /api/agents/me/statistics` | ناقص |

**15 عمليات مقترحة** في الـ Agent Register.

ملاحظة: الـ Attachments API موجودة بالفعل في `test`، لذلك ما نضيفوش عمليات upload/download جديدة للقائمة. نحتاجو فقط نراجعو كيفاش نربطو الصور بالـ Intervention ونفرضو الصلاحيات والتصنيف الصحيح.

<FileCite ref_id="turn0file6" />

## 11. شنوّة يلزمنا نراجعو قبل التنفيذ؟

| العنصر | علاش نراجعوه؟ |
|---|---|
| `InterventionService` | نعرفو العمليات الموجودة فعلًا |
| `InterventionDAO` | نعرفو شنوّة متوفر في persistence |
| `Affectation` | نتحققو من علاقة التدخّل بالإسناد |
| `Agent` و `Service` | نثبتو قواعد الصلاحيات |
| `PieceJointeService` | نربطو الصور بالتدخّلات |
| `NotificationService` | نعرفو كيفاش نضيفو إشعارات التدخّلات |
| `HistoriqueStatut` | نضمنو تسجيل تغييرات الحالة |

**الحالة الحالية:**

<box border radius="lg" padding={3} gap={2}>
  <row align="center" justify="between">
    **Public Data Specification**
    <badge color="success">Completed v1</badge>
  </row>
  <row align="center" justify="between">
    **Citizen Data Specification**
    <badge color="success">Completed v1</badge>
  </row>
  <row align="center" justify="between">
    **Agent Data Specification**
    <badge color="success">Completed v1</badge>
  </row>
  <row align="center" justify="between">
    **Administrator Data Specification**
    <badge color="warning">Next</badge>
  </row>
  <divider color="subtle"/>
  <text color="secondary" size="sm">ما تبدّل حتى شيء في GitHub أو قاعدة البيانات. الـ APIs المذكورة كـ missing ما زالت مقترحات إلى أن نعملو الـ Master API Audit.</text>
</box>

المرحلة الجاية هي **Administrator Data Specification**. بعدها نعملو Master API Register موحّد، ننحّيو التكرار، ونفرّقو بين الموجود والناقص واللي يلزمو تعديل. وقتها نبدأو implementation بالترتيب الصحيح، موش نخلقو endpoints بالجملة وبعد نكتشفو اللي بعضها موجود أصلًا.

## You

abda

## ChatGPT

نبدأو بـ **Administrator Data Specification v1**.

الـ Administrateur هو المسؤول المركزي على القرارات الإدارية في CiviTrack: validation، priorité النهائية، توزيع الـ Signalements على الـ Services، إدارة الـ Agents والـ Zones، ومعالجة الـ Contestations. عكس الـ Agent، عندو رؤية global على المنظومة، موش محصورة في Service واحد.

باش نفصل بين صلاحياته، البيانات اللي تظهرلو، والعمليات اللي يلزمها API، مع الحفاظ على الـ Business Rules اللي ثبتناهم قبل.

## 1. قواعد صلاحيات الـ Administrateur

الـ Administrateur المركزي عندو الصلاحيات التالية:

- يشوف جميع الـ Signalements.
- يعالج الـ Signalements اللي تستنّى في Validation.
- يحدّد الـ Priorité النهائية.
- يرفض Signalement مع تسجيل السبب.
- يصرّح بـ Doublon ويربطه بالـ Signalement الأصلي.
- يعيّن Signalement إلى Service.
- ينقل Signalement من Service إلى آخر مع الاحتفاظ بتاريخ الإسنادات.
- يدير Services وAgents وCompétences وZones.
- يعالج Contestations متاع المواطنين.
- يتابع الإحصائيات العامة.

الـ Validation والـ Rejection من اختصاص الـ Administrateur وحدو. والـ priorité اللي يقدّرها الـ Questionnaire تبقى indicative إلى أن يحدّد هو الأولوية النهائية. <FileCite ref_id="turn1file6" />

## 2. Navigation متاع Administrator

نعتمدو الـ Navigation Audit اللي حددناها قبل:

| الصفحة | المحتوى |
|---|---|
| Admin Dashboard | المؤشرات العامة والتنبيهات |
| All Reports | جميع الـ Signalements، وفيها Validation Queue كـ Tab |
| Report Details | التفاصيل والقرارات الإدارية |
| Assignments | الإسنادات والتحويلات وتاريخها |
| Contestations | مراجعة الاعتراضات واتخاذ القرار |
| Services | إدارة الخدمات، مع Tabs للـ Compétences والتغطية الجغرافية |
| Agents | إدارة حسابات الموظفين والـ Agents |
| Geographic Zones | إدارة المناطق |
| Global Statistics | الإحصائيات والتقارير |
| Notifications | الصفحة المشتركة |
| Profile | الصفحة المشتركة |

ما نعملوش صفحة مستقلة لكل Tab. مثلاً Compétences جزء من Services، وValidation Queue جزء من All Reports. هكّا نتفاداو تضخيم الـ Navigation بلا فائدة.

## 3. Admin Dashboard

### البيانات المطلوبة

| Field | الوصف |
|---|---|
| `totalReports` | مجموع التصاريح |
| `pendingValidation` | تستنّى Validation |
| `validatedReports` | تم قبولها |
| `rejectedReports` | تم رفضها |
| `activeReports` | ما زالت في المعالجة |
| `resolvedReports` | تم حلها |
| `duplicateReports` | مصنفة Doublon |
| `pendingContestations` | اعتراضات تستنّى قرار |
| `activeServices` | عدد الخدمات النشطة |
| `activeAgents` | عدد الـ Agents النشطين |
| `scheduledInterventions` | التدخلات المبرمجة |
| `completedInterventions` | التدخلات المكتملة |

### Widgets

- Répartition des signalements par statut.
- Répartition par type de problème.
- Répartition par priorité.
- Signalements حسب Zone.
- Evolution الشهرية للتصاريح.
- Contestations en attente.
- آخر القرارات الإدارية.

### API مقترح

`GET /api/admin/dashboard`

<badge color="warning">ناقص في test</badge>

الـ Dashboard لازم يكون فيه filters زمنية، ويستعمل Aggregations من الـ Backend بدل تحميل جميع الـ Signalements وحساب المؤشرات في JavaFX.

---

## 4. All Reports و Validation Queue

### All Reports

تحتوي على جميع الـ Signalements مع:

- Reference.
- Titre.
- Type de problème.
- Statut.
- Priorité.
- Zone.
- Date de création.
- Date de dernière modification.
- Service الحالي.
- Agent المسؤول، إذا كان موجوداً.

Filters:

- Statut.
- Priorité.
- Type de problème.
- Zone.
- Service.
- Date de création.
- Date de validation.
- Search بالـ Reference أو العنوان.

### Validation Queue

هي Tab داخل All Reports، تعرض فقط:

`EN_ATTENTE_VALIDATION`

كل عنصر يفتح Report Details، وينجم الـ Admin يراجع:

- معلومات التصريح.
- Location.
- Questionnaire responses.
- الأولوية التقديرية.
- الصور والملفات.
- احتمال وجود Duplicate.
- تاريخ التصريح.

### القرارات الإدارية

**Valider:**
- تحديد Priorité نهائية.
- تسجيل ملاحظة إدارية اختيارية.
- تغيير الحالة إلى `VALIDE`.
- إسناد الـ Signalement إلى Service في مرحلة لاحقة.

**Rejeter:**
- تحديد سبب الرفض.
- تسجيل القرار في الـ History.
- تغيير الحالة إلى `REJETE`.

**Déclarer Doublon:**
- اختيار Signalement الأصلي.
- تسجيل العلاقة بين التصريحين.
- تغيير حالة التصريح المكرر إلى `DOUBLON`.
- الاحتفاظ بالتصريح في التاريخ، وعدم معاملته كـ Workflow مستقل.

### APIs

| Method | Endpoint | الحالة في `test` |
|---|---|---|
| GET | `/api/admin/signalements` | ناقص |
| GET | `/api/admin/signalements/pending` | ناقص |
| GET | `/api/signalements/{id}` | ناقص |
| POST | `/api/signalements/{id}/valider` | موجود |
| POST | `/api/signalements/{id}/rejeter` | موجود |
| POST | `/api/signalements/{id}/doublon` | ناقص |

الـ Validate والـ Reject موجودين بالفعل في `RoutesMetierHttp`، والـ Service يفرض صلاحية Admin وحالة الانتظار. لكن ما عناش API للـ Listing والـ Details في baseline `test`.

<FileCite ref_id="turn1file4" />

## 5. Assignments Management

الـ Admin يشوف جميع الإسنادات الحالية والسابقة.

### Data المطلوبة

| Field | الوصف |
|---|---|
| `id` | Assignment ID |
| `signalementId` | Signalement |
| `signalementReference` | Reference |
| `serviceId` | Service |
| `serviceName` | اسم الخدمة |
| `dateDebut` | بداية الإسناد |
| `dateFin` | نهاية الإسناد |
| `active` | هل الإسناد نشط؟ |
| `motifTransfert` | سبب التحويل |
| `assignedBy` | المسؤول عن الإسناد |

### Actions

- Affecter إلى Service.
- Consulter l'affectation active.
- Consulter l'historique.
- Transférer إلى Service آخر.

### Business Rules

- Signalement عندو Affectation نشطة واحدة كحد أقصى.
- عند التحويل، نسكرو الإسناد القديم وننشؤو إسناد جديد.
- ما نمسحوش الإسنادات السابقة.
- الـ Agent المسؤول لازم يكون تابع للـ Service المرتبط بالإسناد.
- الـ Service المختار لازم يكون عندو Compétences مناسبة للمشكلة، حسب قواعد التوزيع المعتمدة.

### APIs مقترحة

- `GET /api/admin/assignments`
- `GET /api/signalements/{id}/assignments`
- `POST /api/signalements/{id}/assignments`
- `POST /api/assignments/{id}/transfer`

<badge color="warning">ناقص في test</badge>

نخليو إسناد Signalement إلى Service منفصل عن تعيين Agent معيّن، إلا إذا الـ UML والـ Service الحالي يفرضو غير ذلك. الـ cahier يتكلم على إسناد التصريح إلى Service، والـ Agent تابع للـ Service.

<FileCite ref_id="turn1file4" />

## 6. Contestations Management

الـ Admin يتعامل مع الاعتراضات اللي يقدّمها المواطن بعد ما يصبح Signalement `RESOLU`.

### قائمة Contestations

لكل Contestation:

- ID.
- Signalement Reference.
- Citizen.
- Motif.
- Description.
- Photos.
- Date de création.
- Statut de contestation.
- Date de décision.
- Décision وملاحظات Admin.

### Actions

- Consulter التفاصيل.
- Accepter.
- Rejeter.
- تسجيل سبب القرار.

### Business Rules المعتمدة

**إذا قبل الـ Admin الاعتراض:**

1. نحتفظو بقرار الاعتراض وتاريخه.
2. نرجعو الـ Signalement إلى `VALIDE`.
3. يدخل من جديد في مسار المعالجة.
4. تتم إعادة إسناده إلى Service.
5. التدخّل القديم يبقى في التاريخ، وما نعاودوش نفعّلوه. إذا لزم، نعملو Intervention جديدة.

**إذا رفض الاعتراض:**

- يبقى الـ Signalement `RESOLU`.
- نسجلو سبب الرفض والقرار.
- المواطن يتلقى Notification.

### APIs مقترحة

- `GET /api/admin/contestations`
- `GET /api/contestations/{id}`
- `POST /api/contestations/{id}/accept`
- `POST /api/contestations/{id}/reject`

<badge color="warning">ناقص في test</badge>

الـ Admin هو صاحب القرار النهائي، وما نخليوش قبول الاعتراض يفعّل Intervention قديمة بطريقة آلية.

<FileCite ref_id="turn1file4" />

## 7. Services Management

صفحة Services تحتوي على Tabs:

1. Liste des Services.
2. Compétences.
3. Couverture géographique.

### A. Services

Data:

- `id`
- `nom`
- `description`
- `telephone`
- `email`
- `actif`
- `dateCreation`
- `agentsCount`
- `assignedReportsCount`

Actions:
- Ajouter Service.
- Modifier.
- Activer / Désactiver.
- Consulter التفاصيل.

API مقترح:

- `GET /api/admin/services`
- `POST /api/admin/services`
- `GET /api/admin/services/{id}`
- `PATCH /api/admin/services/{id}`
- `PATCH /api/admin/services/{id}/status`

### B. Compétences

كل Service عندو مجموعة Compétences مرتبطة بأنواع المشاكل اللي ينجم يعالجها.

Data:

- `id`
- `serviceId`
- `typeProbleme`
- `description`

Actions:
- Ajouter compétence.
- Modifier.
- Supprimer.

API مقترح:

- `GET /api/admin/services/{id}/competences`
- `POST /api/admin/services/{id}/competences`
- `PATCH /api/admin/competences/{id}`
- `DELETE /api/admin/competences/{id}`

### C. Couverture géographique

نحددو الـ Zones اللي كل Service مسؤول عليها.

Data:

- `serviceId`
- `zoneId`
- `zoneName`
- `active`

API مقترح:

- `GET /api/admin/services/{id}/zones`
- `PUT /api/admin/services/{id}/zones`

الـ `PUT` ينجم يعوّض قائمة التغطية كاملة في عملية واحدة، مع validation ضد التكرار والـ Zones غير الموجودة.

<badge color="warning">APIs المقترحة ناقصة في test</badge>

## 8. Agents Management

صفحة لإدارة الموظفين والـ Agents.

### Data المطلوبة

- `id`
- `matricule`
- `nom`
- `prenom`
- `email`
- `telephone`
- `serviceId`
- `serviceName`
- `role`
- `actif`
- `dateCreation`

### Actions

- Ajouter Agent.
- Modifier معلوماته.
- ربطه بـ Service.
- تغيير Service.
- Activer / Désactiver.
- Consulter التفاصيل.

### Business Rules

- Matricule فريد.
- Email فريد.
- كل Agent تابع لـ Service واحد.
- ما نخليوش Agent désactivé يبدأ Interventions جديدة.
- تغيير Service لازم يحافظ على تاريخ الإسنادات والتدخّلات القديمة.
- كلمات السر تتخزّن Hashées، وما ترجعش أبداً في DTO.

### APIs مقترحة

- `GET /api/admin/agents`
- `POST /api/admin/agents`
- `GET /api/admin/agents/{id}`
- `PATCH /api/admin/agents/{id}`
- `PATCH /api/admin/agents/{id}/service`
- `PATCH /api/admin/agents/{id}/status`

<badge color="warning">ناقص في test</badge>

## 9. Geographic Zones

صفحة لإدارة المناطق الجغرافية.

### Data

- `id`
- `nom`
- `description`
- `latitude`
- `longitude`
- `geometry` أو الحدود الجغرافية إذا كانت مدعومة في الـ Model.
- `active`
- `servicesCount`
- `reportsCount`

### Actions

- Ajouter Zone.
- Modifier.
- Désactiver.
- Consulter Signalements المرتبطة بها.
- Consulter Services اللي تغطيها.

### APIs مقترحة

- `GET /api/admin/zones`
- `POST /api/admin/zones`
- `GET /api/admin/zones/{id}`
- `PATCH /api/admin/zones/{id}`
- `PATCH /api/admin/zones/{id}/status`

<badge color="warning">ناقص في test</badge>

ما نفترضوش أن `geometry` موجودة في الـ Model الحالي. يلزم نراجعو تمثيل Zone في UML وDAO قبل تحديد DTO النهائي. الإحداثيات وحدها ما تعوّضش بالضرورة حدود منطقة جغرافية.

## 10. Global Statistics

صفحة تحليلية للـ Administrateur المركزي.

### KPIs

- Total Signalements.
- Signalements par statut.
- Signalements par priorité.
- Signalements par catégorie.
- Signalements par Zone.
- Signalements par Service.
- Délai moyen de validation.
- Délai moyen de traitement.
- Taux de résolution.
- Nombre de contestations acceptées / rejetées.
- Nombre d'interventions terminées / reportées / annulées.

### Filters

- Période.
- Zone.
- Service.
- Type de problème.
- Statut.
- Priorité.

### API مقترح

`GET /api/admin/statistics`

مع Query parameters للفترة والـ filters.

<badge color="warning">ناقص في test</badge>

مهم: نفرّقو بين مدة التدخّل ومدة معالجة Signalement كاملة. الأولى من بداية إلى نهاية Intervention، والثانية من تاريخ التصريح إلى قرار الحل. خلطهم يعطي مؤشرات مضلّلة.

## 11. Notifications و Profile

نستعملو نفس الصفحات المشتركة:

**Notifications**
- إشعارات القرارات الإدارية.
- إشعارات الـ Contestations.
- إشعارات تغييرات الـ Services والـ Assignments إذا كانت موجهة للـ Admin.
- Mark as read.

**Profile**
- Nom / Prénom.
- Email.
- Téléphone.
- Modification mot de passe.
- Informations de session.

ما نضيفوش إدارة Préférences الخاصة بالمواطنين إلى Profile متاع Admin. هذي وظيفة مختلفة.

---

## 12. Administrator API Gap Register v1

| المجال | API operations المقترحة | الحالة |
|---|---:|---|
| Dashboard | 1 | ناقص |
| All Reports | 2 | ناقص |
| Validation / Rejection | 2 | موجود |
| Duplicate | 1 | ناقص |
| Assignments | 4 | ناقص |
| Contestations | 4 | ناقص |
| Services | 5 | ناقص |
| Compétences | 4 | ناقص |
| Service Zones | 2 | ناقص |
| Agents | 6 | ناقص |
| Geographic Zones | 5 | ناقص |
| Statistics | 1 | ناقص |

<box border radius="lg" padding={3} gap={2}>
  **نتيجة Administrator Specification v1**
  <grid columns={2} gap={2}>
    <grid-item>
      <title size="2xl" color="success" tabularNums>2</title>
      <text color="secondary" size="xs">عمليات موجودة</text>
    </grid-item>
    <grid-item>
      <title size="2xl" color="warning" tabularNums>33</title>
      <text color="secondary" size="xs">عمليات مقترحة ناقصة</text>
    </grid-item>
  </grid>
  <text color="secondary" size="xs">الأعداد أولية، قبل دمج الـ APIs المشتركة وإزالة التكرار في Master Register.</text>
</box>

## 13. Master API Audit: المرحلة التالية

توا عنا 4 Specifications:

- Public.
- Citizen.
- Agent.
- Administrator.

الخطوة التالية موش نبدأو نكتبو 33 + 15 + 17 endpoint. هذا بالضبط كيفاش تتخلق مشاريع فيها 4 طرق مختلفة لعمل نفس الحاجة.

نعملو **Master API Register** موحّد فيه:

1. كل API operation مطلوبة.
2. الـ HTTP Method والـ Endpoint النهائي.
3. الأدوار المسموح لها.
4. Request DTO وResponse DTO.
5. Validation وBusiness Rules.
6. هل موجودة في `test`، ناقصة، أو موجودة وتحتاج تعديل.
7. الـ Service والـ DAO المسؤولين.
8. Dependencies والـ Integration Tests المطلوبة.

وبعدها نراجعو الـ Services والـ DAO الموجودين فعلياً، ونثبتو شنوّة يلزم يتبرمج من جديد وشنوّة يلزم فقط HTTP route.

**الحالة الحالية:** Administrator Specification v1 مكتملة. ما فما حتى تعديل على GitHub أو قاعدة البيانات، وما زلنا ما بعثنا حتى Prompt إلى Stitch.

## You

abda

## ChatGPT

نبداو بـ **Master API Register v1** متاع CiviTrack.

باش نلمّ الـ API متاع Public وCitizen وAgent وAdministrator في registre واحد، وننحّي الـ duplicates. كل operation باش تاخو status واضح:

- **EXISTING**: موجودة ومثبتة في Backend متاع `test`.
- **MISSING**: ما عندهاش HTTP route مثبتة.
- **EXTENSION**: route موجودة، أما يلزمها توسيع أو تعديل.
- **TO VERIFY**: يلزم مراجعة Services/DAO قبل ما نقرّروا.

الـ baseline هو `test` على commit `d9b58840...`. ما نمسّوش GitHub ولا قاعدة البيانات في المرحلة هاذي.

## 1. Master API Register v1

اعتمدت الـ routes الموجودة في `test`، وبعدها قارنتها بالـ Services والـ DAO contracts الموجودة في نفس branch.

### A. Existing APIs

<badge color="success">12 operations verified</badge>

| Domain | Method | Endpoint | Access |
|---|---|---|---|
| Authentication | POST | `/api/auth/login` | Public |
| Authentication | POST | `/api/auth/logout` | Authenticated |
| Signalement | POST | `/api/signalements/creation` | Public أو Citizen حسب mode |
| Signalement | POST | `/api/signalements/{id}/valider` | Admin |
| Signalement | POST | `/api/signalements/{id}/rejeter` | Admin |
| Attachments | GET | `/api/signalements/{id}/pieces-jointes` | Authenticated |
| Attachments | POST | `/api/signalements/{id}/pieces-jointes` | Authenticated |
| Attachments | GET | `/api/pieces-jointes/{id}/download` | Authenticated |
| Attachments | PATCH | `/api/pieces-jointes/{id}` | Authenticated |
| Attachments | DELETE | `/api/pieces-jointes/{id}` | Authenticated |
| Notifications | GET | `/api/notifications` | Authenticated |
| Notifications | GET | `/api/notifications/unread` | Authenticated |

ملاحظات مهمة:

- `GET /api/auth/me` موجود في feature branch متاع JavaFX، موش في baseline `test`.
- Questionnaire definition عندها Service، أما ما عندهاش HTTP route.
- Anonymous creation موجودة، أما upload متاع الصور يتطلب authentication حاليا.
- Validation وRejection موجودين، لكن ما عناش API تجيب قائمة الـ reports اللي تستنى validation. بالتالي Validation Queue ما تنجمش تتعبّى بالـ data الحقيقية حاليا.

### B. Public APIs

| Operation | Endpoint المقترح | Status |
|---|---|---|
| Public reports list + map | `GET /api/public/signalements` | <badge color="danger">MISSING</badge> |
| Public report details | `GET /api/public/signalements/{reference}` | <badge color="danger">MISSING</badge> |
| Active questionnaire | `GET /api/public/questionnaire/active` | <badge color="warning">EXTENSION</badge> |
| Anonymous tracking | `POST /api/public/signalements/tracking` | <badge color="danger">MISSING</badge> |
| Citizen registration | `POST /api/auth/register` | <badge color="danger">MISSING</badge> |

`GET questionnaire` تعتبر Extension خاطر `QuestionnaireService.chargerDefinitionActive()` موجودة بالفعل. يلزم فقط HTTP route وDTO آمن.

### C. Citizen APIs

| Operation | Endpoint المقترح | Status |
|---|---|---|
| Dashboard | `GET /api/citizens/me/dashboard` | MISSING |
| My reports | `GET /api/citizens/me/signalements` | MISSING |
| Link anonymous report | `POST /api/citizens/me/signalements/link` | MISSING |
| Report details | `GET /api/signalements/{id}` | MISSING |
| Report history | `GET /api/signalements/{id}/historique` | MISSING |
| Comments list | `GET /api/signalements/{id}/commentaires` | MISSING |
| Add comment | `POST /api/signalements/{id}/commentaires` | MISSING |
| Edit comment | `PATCH /api/commentaires/{id}` | MISSING |
| Delete comment | `DELETE /api/commentaires/{id}` | MISSING |
| Add confirmation | `POST /api/signalements/{id}/confirmations` | MISSING |
| Withdraw confirmation | `DELETE /api/signalements/{id}/confirmations/me` | MISSING |
| Create contestation | `POST /api/signalements/{id}/contestations` | MISSING |
| My contestation | `GET /api/signalements/{id}/contestations/me` | MISSING |
| Mark notification read | `PATCH /api/notifications/{id}/read` | EXTENSION |
| Mark all notifications read | `PATCH /api/notifications/read-all` | MISSING |
| Read profile | `GET /api/users/me` | MISSING |
| Update profile | `PATCH /api/users/me` | MISSING |
| Change password | `POST /api/users/me/password` | MISSING |
| Read notification preferences | `GET /api/users/me/notification-preferences` | MISSING |
| Update notification preferences | `PATCH /api/users/me/notification-preferences` | MISSING |

**تصحيح مهم من مراجعة DAO:** `NotificationDAO` فيه بالفعل `markAsRead()`. لكن `NotificationService` ما عندوش method تستعملها مع verification متاع صاحب الـ notification. لذلك العملية مازالت ناقصة في Service وHTTP، موش ناقصة في persistence.

### D. Agent APIs

| Operation | Endpoint المقترح | Status |
|---|---|---|
| Agent dashboard | `GET /api/agents/me/dashboard` | MISSING |
| Service reports | `GET /api/agents/me/signalements` | MISSING |
| Report details | `GET /api/signalements/{id}` | MISSING |
| Report history | `GET /api/signalements/{id}/historique` | MISSING |
| Report interventions | `GET /api/signalements/{id}/interventions` | MISSING |
| My interventions | `GET /api/agents/me/interventions` | MISSING |
| Intervention details | `GET /api/interventions/{id}` | MISSING |
| Intervention history | `GET /api/interventions/{id}/historique` | MISSING |
| Create intervention | `POST /api/signalements/{id}/interventions` | MISSING |
| Start intervention | `POST /api/interventions/{id}/start` | MISSING |
| Complete intervention | `POST /api/interventions/{id}/complete` | MISSING |
| Postpone intervention | `POST /api/interventions/{id}/postpone` | MISSING |
| Cancel intervention | `POST /api/interventions/{id}/cancel` | MISSING |
| Update work report | `PATCH /api/interventions/{id}/work-report` | MISSING |
| Service statistics | `GET /api/agents/me/statistics` | MISSING |

الـ Agent ID والـ Service ID لازم يتحصل عليهم الـ Backend من session. ما نخليوش Agent يبعث `serviceId` في request ويختار وحده شنوّة يشوف. البشر عندهم خيال واسع في الحاجات اللي ما يلزمهمش يتحكّموا فيها.

### E. Administrator APIs

| Operation | Endpoint المقترح | Status |
|---|---|---|
| Admin dashboard | `GET /api/admin/dashboard` | MISSING |
| All reports | `GET /api/admin/signalements` | MISSING |
| Pending validation | `GET /api/admin/signalements/pending` | MISSING |
| Report details | `GET /api/signalements/{id}` | MISSING |
| Mark duplicate | `POST /api/signalements/{id}/doublon` | MISSING |
| All assignments | `GET /api/admin/assignments` | MISSING |
| Report assignments | `GET /api/signalements/{id}/assignments` | MISSING |
| Assign to service | `POST /api/signalements/{id}/assignments` | MISSING |
| Transfer assignment | `POST /api/assignments/{id}/transfer` | MISSING |
| Contestations list | `GET /api/admin/contestations` | MISSING |
| Contestation details | `GET /api/contestations/{id}` | MISSING |
| Accept contestation | `POST /api/contestations/{id}/accept` | MISSING |
| Reject contestation | `POST /api/contestations/{id}/reject` | MISSING |
| Services list | `GET /api/admin/services` | MISSING |
| Create service | `POST /api/admin/services` | MISSING |
| Service details | `GET /api/admin/services/{id}` | MISSING |
| Update service | `PATCH /api/admin/services/{id}` | MISSING |
| Service status | `PATCH /api/admin/services/{id}/status` | MISSING |
| Service competencies | `GET /api/admin/services/{id}/competences` | MISSING |
| Add competency | `POST /api/admin/services/{id}/competences` | MISSING |
| Update competency | `PATCH /api/admin/competences/{id}` | MISSING |
| Delete competency | `DELETE /api/admin/competences/{id}` | MISSING |
| Service zones | `GET /api/admin/services/{id}/zones` | MISSING |
| Update service zones | `PUT /api/admin/services/{id}/zones` | MISSING |
| Agents list | `GET /api/admin/agents` | MISSING |
| Create agent | `POST /api/admin/agents` | MISSING |
| Agent details | `GET /api/admin/agents/{id}` | MISSING |
| Update agent | `PATCH /api/admin/agents/{id}` | MISSING |
| Change agent service | `PATCH /api/admin/agents/{id}/service` | MISSING |
| Agent status | `PATCH /api/admin/agents/{id}/status` | MISSING |
| Zones list | `GET /api/admin/zones` | MISSING |
| Create zone | `POST /api/admin/zones` | MISSING |
| Zone details | `GET /api/admin/zones/{id}` | MISSING |
| Update zone | `PATCH /api/admin/zones/{id}` | MISSING |
| Zone status | `PATCH /api/admin/zones/{id}/status` | MISSING |
| Global statistics | `GET /api/admin/statistics` | MISSING |

الـ endpoints المشتركة كيف `GET /api/signalements/{id}` ما تتعاودش في implementation. نفس route ونفس DTO structure، لكن permissions والـ returned fields يتبدّلوا حسب الدور.

---

## 2. أهم نتيجة من مراجعة Services وDAO

هنا ظهرت نقطة مهمة: **وجود DAO لا يعني أن الـ business workflow مكتمل.**

الـ DAO contracts في `test` عندها تغطية أوسع بكثير من HTTP Backend الحالي.

<box border radius="lg" gap={3} padding={3}>
  **الـ Service Layer الموجود فعليا**

  <row align="center" justify="between">
    SignalementService

    <badge color="success">EXISTS</badge>
  </row>
  Validation / rejection مع Admin authorization وtransaction وstatus history.

  <divider color="subtle"/>
  <row align="center" justify="between">
    NotificationService

    <badge color="success">EXISTS</badge>
  </row>
  Consultation، unread notifications، creation، channel preferences.

  <divider color="subtle"/>
  <row align="center" justify="between">
    QuestionnaireService

    <badge color="success">EXISTS</badge>
  </row>
  Active definition، validation des réponses، suggested priority.

  <divider color="subtle"/>
  <row align="center" justify="between">
    CreationSignalementService

    <badge color="success">EXISTS</badge>
  </row>
  Signalement creation workflow.

  <divider color="subtle"/>
  <row align="center" justify="between">
    PieceJointeService

    <badge color="success">EXISTS</badge>
  </row>
  Private attachment management.

  <divider color="subtle"/>
  <row align="center" justify="between">
    ZoneGeographiqueService

    <badge color="success">EXISTS</badge>
  </row>
  Geographic zone operations المستعملة في creation.

  <divider color="subtle"/>
  **Dedicated services for comments, confirmations, contestations, assignments, interventions, user profile, admin management and dashboards**

  <badge color="danger">NOT FOUND IN SERVICE DIRECTORY</badge>
</box>

### DAO capabilities اللي لقيناها

| DAO | Capabilities موجودة في contract |
|---|---|
| `SignalementDAO` | Find, search-related persistence, update details/status, duplicate association |
| `AffectationDAO` | Create, active assignment lookup, history, close |
| `InterventionDAO` | Find, insert, update, report interventions |
| `ContestationDAO` | Insert, pending list, record decision |
| `CommentaireDAO` | Insert, update, delete, list |
| `ConfirmationDAO` | Insert, active lookup, preserve active/inactive history |
| `ServiceDAO` | Create, update, list active, activate/deactivate |
| `CompetenceServiceDAO` | CRUD competencies |
| `ServiceZoneDAO` | Add/remove service-zone associations |
| `ZoneGeographiqueDAO` | Find, spatial lookup, insert, update |
| `UtilisateurDAO` | Find, registration, profile update, password hash, activation |
| `EmployeDAO` | Employee details and service lookup |
| `CitoyenDAO` | Citizen profile and notification preferences |
| `NotificationDAO` | Read, unread, mark as read, delivery status |

**النتيجة:** ما يلزمناش نعاودوا نكتبوا DAO functionality موجودة. يلزمنا نعملوا Services orchestration، authorization، validation، transactions، وبعدها HTTP routes.

---

## 3. Corrections على الـ API proposals

بعد مراجعة contracts، نثبتوا القرارات التالية:

1. **Assignments:** `AffectationDAO` موجود ويدعم active assignment وhistory. يلزم Service يضمن transfer atomically: close old assignment + create new one + update report history.
2. **Interventions:** `InterventionDAO` موجود، لكن ما لقيناش `InterventionService`. يلزم Service يطبّق transitions، postponement reason، work report، authorization.
3. **Contestations:** `ContestationDAO` يدعم pending list وdecision recording. يلزم Service يربط القرار بتغيير حالة Signalement في نفس transaction.
4. **Comments / Confirmations:** DAO موجودين. يلزم Services يطبقوا ownership والقيود، خاصة confirmation واحدة active لكل citizen/report.
5. **User Profile:** DAO يدعم profile وpassword hash. يلزم Service يربط التغيير بالـ authenticated user ويتعامل مع password hashing.
6. **Services / Competencies / Zones:** الـ DAO مفصولين، لذلك management operations لازم تنسّق بين أكثر من DAO وقت يلزم.
7. **Dashboard / Statistics:** ما نضيفوش Dashboard APIs تعتمد على حسابات في Java من آلاف records. يلزم نحدد queries مناسبة للـ DAO أو read-specific DAO methods بعد مراجعة الأداء.

---

## 4. DTO and security standards

باش ما يكونش عندنا API كل route فيها conventions مختلفة، نعتمدوا هالقواعد المشتركة:

| Concern | Standard |
|---|---|
| Identity | من authenticated session فقط |
| Role | Backend authorization، موش role يختاره client |
| Pagination | `page`, `size`, `sort` |
| Errors | Consistent error response |
| Dates | ISO 8601 |
| IDs | Positive numeric IDs |
| Passwords | Never returned in DTO |
| Storage | No physical/private storage paths exposed |
| Anonymous tracking | Reference + secret code في POST body |
| Status transitions | Business Service only |
| Sensitive details | Role-specific DTO projection |

الـ HTTP layer ما تعملش SQL ولا business decisions. تبقى:

`HTTP Route → DTO validation → Service → DAO → MySQL`

---

## 5. Implementation dependencies

الترتيب المنطقي حسب dependencies:

<list connector="solid" marker="number" gap={2}>
  <list-item>
    **Core read operations**

    Signalement details, history, reports listing, questionnaire endpoint.
  </list-item>
  <list-item>
    **Core workflow Services**

    Assignment, intervention, contestation, comments, confirmations.
  </list-item>
  <list-item>
    **Public and Citizen APIs**

    Public map, tracking, My Reports, profile, registration.
  </list-item>
  <list-item>
    **Agent and Admin APIs**

    Work queues, management CRUD, decisions and statistics.
  </list-item>
  <list-item>
    **Dashboards and notifications**

    Aggregated read queries, mark-read, dashboard DTOs.
  </list-item>
  <list-item>
    **JavaFX integration**

    Only after the API contracts and authorization tests are stable.
  </list-item>
</list>

## 6. Current checkpoint

<box border radius="lg" padding={3} gap={2}>
  <row align="center" justify="between">
    **Master API Register v1**

    <badge color="success">Completed</badge>
  </row>
  <row align="center" justify="between">
    **Existing HTTP operations**

    **12**
  </row>
  <row align="center" justify="between">
    **Service / DAO capability audit**

    <badge color="success">Initial audit completed</badge>
  </row>
  <row align="center" justify="between">
    **Missing business Services**

    <badge color="warning">Require detailed audit</badge>
  </row>
  <row align="center" justify="between">
    **GitHub / database modifications**

    <badge color="success">None</badge>
  </row>
  <divider color="subtle"/>
  **Next work:** نعملوا Service-by-Service audit للـ business workflows الموجودة في DAO contracts، ونثبتوا لكل واحدة methods المطلوبة، transactions، authorization، validation وtest cases قبل ما نكتبوا أي implementation.
</box>

ملاحظة أخيرة: الـ Master Register هذا **v1**، موش عقد API نهائي. أسماء بعض endpoints والـ DTOs تبقى قابلة للتعديل بعد ما نراجعوا UML وServices بالتفصيل، خاصة تفاصيل anonymous tracking وcontestations وintervention transitions.

## You

fhmtk, kml eli ba3do

## ChatGPT

نكملوا بالمرحلة اللي بعدها: **Service Layer Audit v1**.

الهدف موش نكتبوا Services جديدة مباشرة. أولاً نثبتوا شنوّة موجود فعلياً في branch `test`، شنوّة ناقص، وشنوّة يلزم يتربط بالـ DAO الموجود.

باش نراجع كل workflow على 5 نقاط: methods، business rules، authorization، transactions، وtests. وبعدها نخرجوا implementation backlog مرتب حسب dependencies.

# Service Layer Audit v1

<badge color="success">Audit completed</badge> <text color="secondary" size="xs">Baseline: `test` · `d9b58840`</text>

راجعت قائمة الملفات الفعلية، موش كان أسماء الـ classes اللي ظهرت في الـ API register. النتيجة: الـ backend عنده أساس قوي في creation، authentication، storage وvalidation، أما أغلب الـ business workflows الأخرى مازالت ما عندهاش Service مخصص.

## 1. Services الموجودة فعلياً

لقيت 7 Services métier رئيسية، إضافة إلى Services متاع authentication وstorage.

| Service | الوظيفة | التقييم |
|---|---|---|
| `CreationSignalementService` | Creation، idempotency، questionnaire، photos، transaction | <badge color="success">Implemented</badge> |
| `SignalementService` | Validation / rejection | <badge color="warning">Partial</badge> |
| `NotificationService` | Creation، consultation، unread، preferences | <badge color="warning">Partial</badge> |
| `PieceJointeService` | Private storage، upload، download، authorization | <badge color="success">Implemented</badge> |
| `QuestionnaireService` | Definition، validation، priority suggestion | <badge color="success">Implemented</badge> |
| `ZoneGeographiqueService` | Automatic/manual zone resolution | <badge color="success">Implemented</badge> |
| `ReconciliationService` | Recovery ومراقبة storage attempts | <badge color="success">Implemented</badge> |

Authentication عندها زادة:
- `AuthentificationService`
- `ServiceAuthentificationAvecSession`
- `GestionnaireSessions`
- `BackendAuthentification`

**الملاحظة:** `SignalementService` و`NotificationService` موجودين، لكن مازالوا ما يغطّيوش كامل العمليات المطلوبة.

Source: [Service package on GitHub](https://github.com/Amuuuuuuuu/OOP-Project/tree/test/src/service)

## 2. Services الناقصة

هاذم ما لقيتلهمش implementation في `src/service` على baseline اللي نراجعوا فيه.

| Service مقترح | المسؤوليات |
|---|---|
| `ConsultationSignalementService` | Details، listings، history، filtering |
| `AffectationService` | Assign، transfer، assignment history |
| `InterventionService` | Schedule، start، complete، postpone، cancel |
| `ContestationService` | Submit، accept، reject |
| `CommentaireService` | Create، edit، delete، ownership |
| `ConfirmationService` | Confirm، withdraw، active confirmation |
| `GestionServiceMunicipal` | CRUD Services، competencies، coverage |
| `GestionAgentService` | Create، update، deactivate، transfer |
| `GestionZoneService` | CRUD geographic zones |
| `GestionUtilisateurService` | Profile، password، notification preferences |
| `SuiviAnonymeService` | Verify reference + secret code، access tracking |
| `InscriptionService` | Citizen registration |
| `StatistiquesService` | Dashboard and statistics queries |

هاذم أسماء تنظيمية مقترحة. ما يلزمناش نعملوا Service لكل endpoint، ولا نخلطوا كل شيء في Service واحدة ضخمة.

---

## 3. Audit حسب الـ workflows

### A. Signalement management

<badge color="warning">Partial</badge>

الموجود:
- `SignalementService.valider()`
- `SignalementService.rejeter()`
- `Signalement.changerStatut()`
- `Signalement.marquerCommeDoublon()`
- `Signalement.definirPrioriteFinale()`

المشكل: الـ Service الحالي ما يوفّرش workflow كامل للـ Admin.

نقاط النقص:

1. Validation ما تستقبلش final priority كجزء من القرار.
2. ما فماش Service لعملية Mark as Duplicate.
3. ما فماش Service لتغيير `RESOLU` بعد قرار Admin.
4. ما فماش Service لقبول contestation وإرجاع Signalement إلى `VALIDE`.
5. ما فماش read operations منظمة للـ details والـ history والـ listings.

**قرارنا:** نوسّعوا `SignalementService` للقرارات الإدارية، ونضيفوا `ConsultationSignalementService` للقراءة.

ما نعملوش Service ثانية تتصرف في نفس transitions بلا سبب.

### B. Affectation management

<badge color="warning">DAO ready, Service missing</badge>

`AffectationDAO` يوفر:
- `findActiveBySignalementId()`
- `findBySignalementId()`
- `findByServiceId()`
- `insert()`
- `close()`

الـ workflow المطلوب:

1. Admin يختار Service.
2. Backend يتحقق من أن Service active.
3. يتحقق من competency حسب `TypeProbleme`.
4. يتحقق من geographic coverage.
5. يغلق الـ ancienne affectation إذا كانت موجودة.
6. ينشئ nouvelle affectation.
7. يغيّر Signalement status.
8. يسجل `HistoriqueStatut`.
9. يحفظ كل شيء في transaction واحدة.

يلزم كذلك التحقق من أن Agent المسؤول تابع للـ Service المختار.

**القرار:** إنشاء `AffectationService` مع transaction orchestration.

### C. Intervention management

<badge color="danger">Important structural gap</badge>

الـ Model `Intervention` عنده methods:

- `demarrerIntervention()`
- `enregistrerTravaux()`
- `terminerIntervention()`
- `reporterIntervention()`
- `annulerIntervention()`

والـ DAO يوفر `findByIdForUpdate()` و`insert()` و`update()`.

لكن ظهرت مشكلة في Business Rules اللي اعتمدناهم:

<box border radius="lg" padding={3} gap={2}>
  **Postponement reason and history**

  الـ Model الحالي `Intervention` ما عندوش `motifReport`، والـ table `intervention` ما عندهاش column خاصة بسبب التأجيل.

  الموجود هو `motif_annulation` فقط.

  كذلك ما لقيتش `HistoriqueIntervention` model أو DAO أو table مخصصة لتاريخ تغييرات التدخلات.
  <badge color="danger">Not supported by current structure</badge>
</box>

هذا يعني ما ننجموش ننفذوا قاعدة التأجيل اللي اتفقنا عليها بطريقة صحيحة بالـ schema الحالي وحده.

**التعديل المطلوب قبل InterventionService:**

- إضافة سبب التأجيل.
- إضافة تاريخ التأجيل.
- حفظ كل تغيير في تاريخ مستقل.
- دعم `nouvelleDate` أو اختيار صريح بأن الموعد الجديد لم يُحدّد بعد، مع السبب.
- إرسال Notification للمواطن.
- عدم تحويل Signalement إلى `RESOLU` بمجرد انتهاء Intervention.

نحتاجوا UML review وDDL migration لهذا الجزء قبل implementation.

### D. Contestation management

<badge color="warning">DAO and Model ready, Service missing</badge>

الموجود:
- `Contestation.accepter()`
- `Contestation.rejeter()`
- `ContestationDAO.findPending()`
- `ContestationDAO.recordDecision()`

الناقص هو orchestration بين Contestation وSignalement.

**قبول contestation:**

- التحقق من Admin.
- التحقق من أن Signalement `RESOLU`.
- تسجيل قرار القبول.
- إعادة Signalement إلى `VALIDE`.
- إضافة HistoriqueStatut.
- الاحتفاظ بالـ anciennes affectations/interventions.
- عدم إعادة تفعيل Intervention القديمة.

**رفض contestation:**

- تسجيل القرار والسبب.
- الاحتفاظ بحالة Signalement `RESOLU`.

العمليتان يلزمهم transaction واحدة.

نحتاجوا كذلك مراجعة طريقة locking للـ contestation وقت القرار لتفادي معالجة نفس الطلب مرتين بالتوازي.

### E. Commentaires and Confirmations

<badge color="warning">DAO ready, Service missing</badge>

**Commentaire**

الـ DAO يدعم CRUD، والـ Model يدعم `modifierContenu()`.

لكن يلزم Service يضمن:
- المستخدم متصل.
- صاحب التعليق هو نفسه اللي يعدّله أو يحذفه.
- التعليق مربوط بالـ Signalement الصحيح.
- منع التعديل أو الحذف من مستخدم آخر.

**Confirmation**

الـ DAO يدعم:
- Insert.
- Active lookup.
- Activation/deactivation.

والـ database فيها `uq_confirmation_active` لضمان confirmation واحدة active لكل citizen/report.

يلزم Service يضمن:
- المستخدم Citizen.
- Signalement يسمح بالـ confirmation.
- ما فماش confirmation active سابقة.
- Withdraw ما يمسحش التاريخ.
- ما تتعملش confirmation جديدة بعد `RESOLU`.

---

## 4. ملاحظات على Architecture

ثلاثة قرارات لازم نحافظوا عليهم:

**1. No Repository layer**

نبقاو على:

`HTTP → Service → DAO → MySQL`

**2. Shared transaction connection**

وقت Service يحتاج أكثر من DAO، كل DAO يستعمل نفس `Connection` داخل `JdbcTransactionManager`.

**3. Business rules in Services and Models**

الـ Route تتحقق من HTTP/DTO، والـ Service يتحقق من authorization والـ workflow، والـ Model يطبق transitions والقواعد الخاصة بالـ entity.

---

## 5. Implementation Backlog المقترح

هذا الترتيب يأخذ بعين الاعتبار dependencies، موش مجرد ترتيب أسماء الـ classes.

<box border radius="lg" padding={3} gap={3}>
  <title size="lg">Phase 1: Core Signalement</title>
  <badge color="success">First priority</badge>
  - [ ] استكمال `SignalementService` بالـ final priority وduplicate.
  - [ ] إنشاء `ConsultationSignalementService`.
  - [ ] إضافة report details/history/listing.
  - [ ] إضافة questionnaire HTTP route.
  - [ ] Tests للـ authorization وstatus transitions.
  <divider color="subtle"/>
  <title size="lg">Phase 2: Assignments</title>
  - [ ] إنشاء `AffectationService`.
  - [ ] Atomic assignment and transfer.
  - [ ] Competency and geographic coverage checks.
  - [ ] Assignment history tests.
  <divider color="subtle"/>
  <title size="lg">Phase 3: Interventions</title>
  - [ ] مراجعة UML وModel.
  - [ ] تصميم intervention history.
  - [ ] إضافة postponement reason.
  - [ ] DDL migration.
  - [ ] إنشاء `InterventionService`.
  - [ ] Workflow integration tests.
  <divider color="subtle"/>
  <title size="lg">Phase 4: Citizen workflows</title>
  - [ ] `CommentaireService`
  - [ ] `ConfirmationService`
  - [ ] `ContestationService`
  - [ ] `SuiviAnonymeService`
  - [ ] `GestionUtilisateurService`
  <divider color="subtle"/>
  <title size="lg">Phase 5: Administration</title>
  - [ ] Service management.
  - [ ] Agent management.
  - [ ] Geographic zones management.
  - [ ] Global statistics.
  - [ ] Dashboard queries.
  <divider color="subtle"/>
  <title size="lg">Phase 6: HTTP integration</title>
  - [ ] Routes and DTOs.
  - [ ] Role-based access.
  - [ ] Integration tests.
  - [ ] API contract verification.
</box>

## 6. أهم القرارات اللي ثبتناهم

| Finding | Decision |
|---|---|
| `SignalementService` incomplete | Extend it |
| No read-oriented Signalement Service | Create one |
| Assignment DAO exists | Reuse it |
| Intervention postponement reason absent | Model + DDL change |
| Intervention history absent | Design and add |
| Contestation workflow incomplete | Dedicated Service |
| Comment/confirmation DAO exists | Reuse, add Services |
| Notification mark-read DAO exists | Extend NotificationService |
| Dashboard queries not audited yet | Review query strategy before implementation |

**الـ Audit هذا ما عمل حتى modification في GitHub ولا في قاعدة البيانات.**

---

## 7. المرحلة التالية

توا نعملوا **Service Contracts & Transaction Design**: نحدّدوا لكل Service methods بالضبط، الـ input/output، الـ DAO dependencies، transactions، authorization والـ test cases.

نبدأوا بـ `SignalementService` و`ConsultationSignalementService`، خاطر هما الأساس اللي تعتمد عليه بقية الـ workflows. وبعد ما نثبتوا Core Signalement، ننتقلوا إلى Affectation ثم Intervention.

**ما نبدأوش JavaFX dashboards ولا Stitch prompts قبل ما تكون هالـ workflows واضحة ومثبتة.**

## You

cho man7bch nbadel chay ana taw fel models wel services t3bt n7b nabda fel design

## ChatGPT

Fhemtk. Taw nوقفو تمامًا موضوع تعديل **Models و Services**. ما عادش باش نزيد نقترح تغييرات فيهم ولا نرجع نفتحو نفس الـaudit. تعبت منهم بما فيه الكفاية. 😅

نحوّلو التركيز رسميًا إلى **CiviTrack UI Design**.

باش نخدمو بالـworkflow هذا:

1. **Design System**: نعتمدو الـspecification اللي حضّرناها، بالـpalette والـtypography والـcomponents والـlogo الموجود في Stitch.
2. **Login Screen**: أول écran نصمّموه، مع احترام الـDesign System الموجود.
3. **Application Shell**: Sidebar + Topbar + Navigation.
4. **Citizen UI**: Dashboard، My Reports، Report Details...
5. **Agent UI**: Dashboard، Service Reports، Interventions...
6. **Admin UI**: Dashboard، Validation Queue، Assignments، Services، Agents...
7. **Responsive Design**: Tablet وMobile.

**قواعد الخدمة من توا:**
- ما نبدلوش Models ولا Services.
- ما نكتبوش JavaFX UI code قبل ما نكملو التصميم ونراجعوه.
- كل écran نراجعوه ونصلّحوه قبل ما نمشيو للي بعده.
- نستعملو نفس الهوية البصرية في جميع الـRoles.
- أي حاجة في التصميم تتعارض مع الـBackend الحالي، نسجلوها كـAPI gap، موش نبدلو الـModels بسببها.

نبدأو بالـ**Login Screen Design Remix**، وبعدها نمشيو بالترتيب.

---

If you want, I can:

- كمّل تدقيق الطبقة الخدمية
- عرّف خطوات التنفيذ المقبلة
- حط خطة للتحقق والاختبار