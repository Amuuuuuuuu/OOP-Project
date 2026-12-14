# Branch · Branch · Branch · Analyse du projet ECOCITY (19) (1) (45) (16)

## You

abda

## You

abda

## ChatGPT

## D9 – Global Statistics

D9 هي آخر شاشة في مجموعة Admin، وهدفها تقديم رؤية إحصائية شاملة على نشاط CiviTrack، موش إدارة Signalements فردياً كيما D2.

النقطة الأساسية في المراجعة: لازم كل KPI وكل Chart يكون عنده تعريف واضح ومصدر بيانات محدد، وإلا تولّي الأرقام مجرد ديكور جميل، وهي مشكلة شائعة في Dashboards.

### 1. Screen Specification

حسب Master UI Specification:

| العنصر | Specification |
|---|---|
| Screen | Global Statistics |
| Role | Admin |
| Purpose | Analyse globale de l'activité CiviTrack |
| Filters | Period, Category, Zone, Service |
| KPIs | مؤشرات عامة حول Signalements والنشاط |
| Visualizations | Bar Charts, Line Charts, Distribution Charts |
| Main Action | Export Report |
| Backend | Global Statistics APIs غير متوفرة |

<AsyncImage query="municipal government analytics dashboard data visualization KPI cards reports bar line charts geographic filters light dashboard" aspectRatio="16:9" width="100%"/>

D9 شاشة مستقلة. ما نخلطوهاش مع D1 Admin Dashboard:

- D1: متابعة سريعة للوضع الحالي واتخاذ قرارات إدارية.
- D9: تحليل أعمق للبيانات عبر فترة زمنية وفلاتر متعددة.

### 2. Cahier de conception

الـ Cahier يعرّف دورة حياة Signalement، ويذكر الحالات التالية:

- `EN_ATTENTE_VALIDATION`
- `VALIDE`
- `AFFECTE_AU_SERVICE_COMPETENT`
- `INTERVENTION_PROGRAMMEE`
- `EN_COURS_INTERVENTION`
- `RESOLU`
- `REJETE`
- `DOUBLON`

كما يفرض تسجيل كل تغيير في Status History لضمان تتبع القرارات والعمليات.

هذه المعلومات تمثل أساساً مناسباً لإحصائيات توزيع Signalements حسب Status، وتحليل تطورها عبر الزمن. لكن الـ Cahier لا يحدد بالتفصيل كل KPI أو طريقة حسابه. <FileCite ref_id="turn0file1" />

### 3. Class Diagram – Data Sources

ما فماش ضرورة لإنشاء Class اسمها `Statistiques` لمجرد عرض Charts.

الإحصائيات تنجم تتحسب انطلاقاً من الـ Business Entities الموجودة:

<box border radius="lg" padding={3} gap={2}>
  <box border radius="md" padding={3} align="center">
    **Signalement**

    <text color="secondary" size="xs">Status, DateCreation, Priorite, TypeProbleme</text>
  </box>
  <grid columns={2} gap={2}>
    <grid-item>
      <box border radius="md" padding={2} align="center">
        **HistoriqueStatut**

        <text color="secondary" size="xs">Status changes</text>
      </box>
    </grid-item>
    <grid-item>
      <box border radius="md" padding={2} align="center">
        **Affectation**

        <text color="secondary" size="xs">Service, Dates</text>
      </box>
    </grid-item>
    <grid-item>
      <box border radius="md" padding={2} align="center">
        **Intervention**

        <text color="secondary" size="xs">Status, Dates</text>
      </box>
    </grid-item>
    <grid-item>
      <box border radius="md" padding={2} align="center">
        **Contestation**

        <text color="secondary" size="xs">Status, Decisions</text>
      </box>
    </grid-item>
  </grid>
  <icon name="arrow-down" color="secondary" size="lg"/>
  <box background="rgba(32,166,154,0.09)" radius="md" padding={3} align="center">
    **Global Statistics**

    <text color="secondary" size="xs">KPIs · Charts · Trends · Export</text>
  </box>
</box>

الـ Class Diagram الحالي يحتوي على العلاقات اللازمة للوصول إلى هذه البيانات:

- Signalement مرتبط بـ ZoneGeographique.
- Signalement مرتبط بـ Affectation.
- Affectation مرتبطة بـ Service.
- Affectation مرتبطة بـ Intervention.
- Signalement مرتبط بـ HistoriqueStatut.
- Signalement مرتبط بـ Contestation.

<FileCite ref_id="turn1file5" />

<badge color="success">Structural Assessment</badge> لا يوجد نقص يستوجب إضافة Business Class خاصة بالإحصائيات. الحسابات تنتمي إلى طبقة Services/Reporting، وليس بالضرورة إلى Domain Model.

### 4. KPIs – نقاط تحتاج تعريفاً دقيقاً

الـ Master يطلب KPIs وCharts، لكن يلزم تحديد طريقة الحساب لكل مؤشر.

| KPI | التعريف المقترح | الإشكال |
|---|---|---|
| Total Reports | عدد Signalements خلال الفترة | DateCreation أم تاريخ آخر تحديث؟ |
| Resolved Reports | عدد Signalements التي وصلت إلى RESOLU | هل نحسب الحالات الحالية أم التاريخية؟ |
| Pending Validation | عدد Signalements الموجودة حالياً في EN_ATTENTE_VALIDATION | واضح نسبياً |
| Active Interventions | عدد التدخلات النشطة | هل تشمل PLANIFIEE وEN_COURS؟ |
| Rejected Reports | عدد Signalements في REJETE | Current Status أم كل عمليات الرفض؟ |
| Contestations | عدد Contestations | الكل أم EN_ATTENTE فقط؟ |

**D9-01 – KPI Definitions**

<badge color="warning">Clarification</badge>

يلزم اعتماد تعريف رسمي لكل KPI، خصوصاً Total Reports وResolved Reports.

مثلاً: إذا Signalement أصبح `RESOLU` ثم رجع إلى `VALIDE` بعد قبول Contestation، هل يبقى محسوباً ضمن Resolved Reports؟

الاقتراح هو التفريق بين:

- Current Status Counts: عدد Signalements حسب حالتها الحالية.
- Historical Events: عدد المرات التي حدث فيها انتقال إلى Status معينة.

هكا ما نخلطوش بين حالة Signalement الحالية وتاريخ العمليات اللي صارت عليه.

### 5. Charts وData Analysis

الـ Visualizations المقترحة:

| Chart | البيانات | الملاحظة |
|---|---|---|
| Reports by Status | Status Distribution | يعتمد Current Status |
| Reports over Time | عدد Signalements حسب الفترة | يعتمد DateCreation |
| Reports by Category | TypeProbleme | يعتمد Category |
| Reports by Zone | ZoneGeographique | يعتمد Zone |
| Reports by Service | Service | يعتمد Active Assignment أو تاريخ التعيين |
| Interventions by Status | StatutIntervention | يعتمد Intervention |
| Resolution Trend | عدد Signalements المحلولة عبر الزمن | يلزم تعريف تاريخ الحل |

**D9-02 – Resolution Date Missing**

<badge color="warning">Data Definition Gap</badge>

في الـ Class Diagram، `Signalement` عندها Status و`HistoriqueStatut` يحتفظ بتغييرات الحالة.

لكن ما يلزمش نفترض وجود `dateResolution` مستقلة دون التحقق من الـ Attributes الفعلية.

إذا نحبوا Resolution Trend تاريخية دقيقة، يمكن استخراج تاريخ أول أو آخر انتقال إلى `RESOLU` من `HistoriqueStatut` حسب التعريف المعتمد.

**D9-03 – Service Statistics Attribution**

<badge color="warning">Clarification</badge>

إذا Signalement تبدّل من Service إلى Service أخرى، لأي Service ننسبوه في الإحصائيات؟

ثلاث طرق ممكنة:

1. Service الحالية.
2. Service اللي كانت مسؤولة خلال الفترة المختارة.
3. جميع Services اللي استقبلت Signalement.

الاقتراح: نعتمد Service الحالية للـ Current Overview، ونستعمل تاريخ Affectations للتحليل التاريخي.

### 6. Filters

الـ Master يطلب:

- Period
- Category
- Zone
- Service

لكن توجد تفاصيل ناقصة:

**D9-04 – Date Filter**

هل Period تعتمد على DateCreation، DateResolution، DateIntervention، أو DateAffectation؟

الاقتراح: تحديد Date Basis بوضوح، وعدم استعمال تاريخ واحد لكل أنواع التحليل.

**D9-05 – Filter Combination**

يلزم الفلاتر تكون قابلة للجمع:

مثلاً:
- Period: آخر 30 يوم.
- Category: Voirie.
- Zone: Tunis.
- Service: Service Voirie.

والـ KPIs والـ Charts يتحدثوا بنفس Filter Context.

**D9-06 – Empty Results**

إذا ما فماش بيانات تطابق الفلاتر، يلزم عرض Empty State واضحة، موش Charts فارغة أو أرقام مضللة.

### 7. Export Report

الـ Master يطلب Export Report، لكن ما يحددش:

- PDF أو Excel أو الاثنين؟
- هل التصدير يشمل KPIs والـ Charts؟
- هل يشمل الفلاتر المختارة؟
- هل يتضمن تاريخ إنشاء التقرير؟
- هل يتم تصدير البيانات الخام أو النتائج المجمعة فقط؟

<badge color="warning">Clarification</badge> **D9-07 – Export Specification**

الاقتراح:
- PDF: تقرير منسق يحتوي KPIs وCharts والفترة والفلاتر.
- Excel: بيانات مجمعة قابلة للتحليل.
- تضمين تاريخ التصدير والفلاتر المستعملة.
- احترام نفس صلاحيات Admin ونطاق البيانات المعروض.

### 8. Use Case Diagram

الـ Use Case Diagram يحتوي على:

**UC32 – Consulter les statistiques globales**، حسب ترقيم الـ Use Cases في المخطط.

Actor: Administrateur.

الـ UC الحالي يغطي الوظيفة الأساسية. أما Export Report فيلزم التحقق من وجوده كجزء من UC32 أو كـ Action داخله.

لا نحتاج Use Case مستقل لكل Chart أو Filter.

نقطة أخرى: الـ Agent عنده UC42 – Consulter les statistiques de son service. هذا مختلف عن D9:

| UC32 | UC42 |
|---|---|
| Admin | Agent |
| Global Statistics | Service Statistics |
| جميع الخدمات | Service متاع Agent فقط |
| تحليل إداري شامل | متابعة أداء الخدمة |

<FileCite ref_id="turn2file1" />

### 9. API Gaps

Endpoints مقترحة:

| Method | Endpoint | الوظيفة |
|---|---|---|
| GET | `/api/admin/statistics/overview` | KPIs |
| GET | `/api/admin/statistics/reports-by-status` | توزيع الحالات |
| GET | `/api/admin/statistics/reports-over-time` | تطور Signalements |
| GET | `/api/admin/statistics/by-category` | حسب Category |
| GET | `/api/admin/statistics/by-zone` | حسب Zone |
| GET | `/api/admin/statistics/by-service` | حسب Service |
| GET | `/api/admin/statistics/interventions` | إحصائيات التدخلات |
| GET | `/api/admin/statistics/export` | Export Report |

هذه API proposals، وليست Endpoints مؤكدة في Backend.

---

## 10. D9 Findings Register

| ID | Finding | الحالة |
|---|---|---|
| D9-01 | KPI definitions and calculation rules | <badge color="warning">Clarification</badge> |
| D9-02 | Historical resolution date definition | <badge color="warning">Data Definition Gap</badge> |
| D9-03 | Service attribution after transfer | <badge color="warning">Clarification</badge> |
| D9-04 | Date filter basis | <badge color="warning">Clarification</badge> |
| D9-05 | Combined filter behavior | <badge color="warning">Clarification</badge> |
| D9-06 | Empty results state | <badge color="warning">Specification Gap</badge> |
| D9-07 | Export formats and content | <badge color="warning">Clarification</badge> |
| D9-08 | Existing Domain Model supports statistics | <badge color="success">Valid</badge> |
| D9-09 | Global Statistics APIs unavailable | <badge color="danger">API Gap</badge> |
| D9-10 | No dedicated Admin HTML in reviewed Interface listing | <badge color="warning">Not implemented in reviewed UI</badge> |

## D9 – النتيجة النهائية

<badge color="warning">Reviewed – Open Findings</badge>

- D9 Screen مستقلة.
- UC32 يغطي Global Statistics.
- UC42 يبقى خاص بإحصائيات Agent.
- Class Diagram يحتوي على الـ Entities اللازمة للإحصائيات.
- ما نحتاجوش Class `Statistiques` جديدة.
- KPI Definitions وDate Basis وService Attribution تحتاج قرارات.
- Resolution Trend تحتاج تعريف تاريخي واضح.
- Export Report specification ناقصة.
- Global Statistics APIs غير متوفرة.
- لا تعديلات على UML أو Backend أو HTML.

---

## إغلاق مراجعة D1–D9

بهذا نكونوا كملنا مراجعة مجموعة شاشات Admin:

| Screen | النتيجة |
|---|---|
| D1 – Admin Dashboard | Reviewed – Open Findings |
| D2 – All Reports | Reviewed – Open Findings |
| D3 – Assignments Management | Reviewed – Open Findings |
| D4 – Assignments Management | Reviewed – Open Findings |
| D5 – Contestations Management | Reviewed – Open Findings |
| D6 – Services Management | Reviewed – Open Findings |
| D7 – Agents Management | Reviewed – Open Findings |
| D8 – Geographic Zones Management | Reviewed – Open Findings |
| D9 – Global Statistics | Reviewed – Open Findings |

ملاحظة تدقيقية: الجدول السابق فيه خطأ ترقيم في D3/D4؛ حسب سجلنا المعتمد، Assignments Management هي D4، وD3 تخص الشاشة التي سبقتها في Master. لذلك ما نعتمدوش هذا الجدول كـ Final Ledger قبل إعادة مطابقة ترقيم الشاشات مع الـ Master.

**المرحلة التالية هي تجميع الـ Findings عبر D1–D9 ومراجعة التغطية الكاملة للـ Use Cases والـ Class Diagram والـ Cahier، قبل الانتقال لأي تنفيذ UI جديد.** <MemoryCite />

## You

abda

## ChatGPT

## CiviTrack – Cross-Document Audit: Consolidation D1–D9

كملنا مراجعة الشاشات التسع الخاصة بمساحة Admin. المرحلة الحالية هي مطابقة النتائج مع بعضها، حتى ما يبقاش عندنا نفس الـ Finding مسجل مرتين، أو قرار في شاشة يتعارض مع قاعدة موجودة في شاشة أخرى.

اعتمدت على الـ Cahier de conception والـ Use Case Diagram المتوفرين في الملفات، وعلى القرارات المسجلة خلال مراجعة الـ Master UI Specification.

### 1. تصحيح ترقيم الشاشات

قبل التجميع، لازم نصحّح خطأ الترقيم اللي ظهر في الجدول السابق.

الـ Admin عنده 8 Screen Templates مستقلة:

| الترقيم | الشاشة |
|---|---|
| D1 | Admin Dashboard |
| D2 | All Reports |
| D3 | Report Details – Admin variant |
| D4 | Assignments Management |
| D5 | Contestations Management |
| D6 | Services Management |
| D7 | Agents Management |
| D8 | Geographic Zones Management |
| D9 | Global Statistics |

D3 هي Admin variant من Shared Report Details، وليست شاشة إضافية ضمن مجموعة Admin الثمانية. لذلك D1–D9 تمثل تسعة محطات مراجعة، لكن عدد شاشات Admin المستقلة يبقى 8.

وزادة، Validation Queue تبقى Tab داخل All Reports، موش Screen مستقلة.

### 2. Consolidated UML Findings

هاذم أهم المشاكل البنيوية اللي ظهرت في المراجعة:

<box border radius="lg" padding={3} gap={3}>
  <row align="center" justify="between">
    **UML Gaps**
    <badge color="danger">4 major findings</badge>
  </row>
  **UML-01 – Employe / Service Multiplicity**

  <text color="secondary" size="sm">D6 + D7</text>
  الـ Class Diagram ما يعكسش قاعدة أن كل Agent ينتمي إلى Service واحدة بالضبط، وأن Service تنجم تضم عدة Agents.

  **UML-02 – Geographic Boundaries**

  <text color="secondary" size="sm">D8</text>
  `ZoneGeographique` ما فيهاش Attribute هندسي لتمثيل Polygon أو MultiPolygon.

  **UML-03 – Contestation Reviewer**

  <text color="secondary" size="sm">D5</text>
  العلاقة المباشرة بين Administrateur وContestation غير ممثلة بوضوح، وبالتالي هوية صاحب القرار الإداري غير مضمونة من الـ UML الحالي.

  **UML-04 – Assignment Transfer Reason**

  <text color="secondary" size="sm">D4</text>
  الـ Class `Affectation` تمثل الإغلاق والتاريخ، لكن ما فيهاش Attribute واضح لتخزين سبب التحويل إذا تقرر أنه إلزامي.
</box>

ملاحظة: D2 عندها أيضاً نقطة تستحق التحقق في Class Diagram، وهي تمثيل العلاقة بين Signalement الأصلي والـ Doublon. نسجلها كـ Finding مستقل فقط بعد مطابقة النسخة الكاملة من الرسم، حتى ما نضيفوش مشكلة اعتماداً على استنتاج غير محسوم.

### 3. Cross-Document Business Rules

هنا نراجع القواعد اللي لازم تبقى ثابتة في كل الشاشات والـ Workflows.

| Business Rule | الشاشات المتأثرة | النتيجة |
|---|---|---|
| Agent belongs to exactly one Service | D6, D7, Agent Space | قاعدة معتمدة، UML يحتاج تصحيح |
| One active Assignment per Signalement | D4, D6, D7 | قاعدة معتمدة |
| Transfer closes old Assignment and creates new one | D4 | قاعدة معتمدة |
| Intervention belongs to an Assignment | D4, Agent Space | قاعدة معتمدة |
| Responsible Agent belongs to Assignment's Service | D4, D7 | قاعدة معتمدة |
| Finishing Intervention does not resolve Signalement | Agent Space, D9 | قاعدة معتمدة |
| Contestation only when status is RESOLU | D5, Report Details | قاعدة معتمدة |
| One pending Contestation per Citizen/Signalement | D5 | قاعدة معتمدة |
| One active confirmation per Citizen/Signalement | Citizen Report Details | قاعدة معتمدة |
| Every Signalement belongs to one Zone | D8, Report Wizard | قاعدة معتمدة |
| Public Map displays validated reports only | Public Map, D2 | قاعدة معتمدة |

هذه القواعد موجودة في متطلبات الـ Cahier، خصوصاً أقسام إدارة الخدمات والتدخلات ومشاركة المواطنين والإشعارات. <FileCite ref_id="turn3file2" /> <FileCite ref_id="turn3file5" />

### 4. Use Case Coverage – نقاط تحتاج متابعة

الـ Use Case Diagram يحتوي على 46 Use Cases، ويغطي الوظائف الرئيسية للأدوار الأربعة والتكاملات الخارجية. <FileCite ref_id="turn3file0" />

لكن توجد نقاط تستحق مراجعة دقيقة:

| Finding | التفاصيل | الحالة |
|---|---|---|
| UC-C01 | Consult All Reports ليس واضحاً كـ UC مستقل | Potential UC Gap |
| UC-C02 | Transfer Assignment غير ممثل كـ UC مستقل | Clarification |
| UC-C03 | Consult Assignment History غير ممثل بوضوح | Clarification |
| UC-C04 | Resolve Report موجود كـ Admin Action في Master، لكن تغطيته في UC Diagram غير محسومة | Potential UC Gap |
| UC-C05 | Anonymous Report Linking يحتاج التحقق من كامل Workflow بعد التحقق من Reference + Secret Code | Review |
| UC-C06 | Withdraw Resolution Confirmation يحتاج التحقق من تمثيله كـ Alternative Flow | Review |

نقطة مهمة: عدم وجود UC مستقل لا يعني دائماً نقصاً. بعض الوظائف تنجم تكون Actions داخل UC أكبر. المطلوب هو التأكد من أن الـ Actor والـ Preconditions والـ Outcome ممثلين بوضوح.

### 5. API Gaps Consolidation

الـ API Gaps تتجمع في المجالات التالية:

| Domain | APIs المطلوبة أو الناقصة |
|---|---|
| Public | Anonymous Tracking, Public Report Details |
| Citizen | Profile, Notifications, Preferences, Comments, Confirmations, Contestations |
| Admin | Dashboard, Reports, Assignments, Contestations |
| Admin | Services, Competencies, Agents, Geographic Zones |
| Admin | Global Statistics, Export |
| Agent | Dashboard, Service Reports, Interventions, Service Statistics |
| Shared | Report Details, History, Attachments |

هذه ليست قائمة نهائية لكل Endpoint، لكنها خريطة للمجالات التي لم نجد لها تغطية مؤكدة في Backend baseline.

**ما زلنا في Audit فقط.** ما فما حتى تغيير في Models أو Services أو Controllers أو Database.

### 6. Findings Register – الحالة المجمعة

<box border radius="lg" padding={3} gap={2}>
  <title size="xl" color="default">Open Findings</title>
  <text color="secondary" size="xs">الحالة الحالية حسب المراجعات السابقة، وليست إحصائية نهائية بعد إزالة التكرار.</text>
  <divider color="subtle"/>
  <row justify="between">
    **UML Gaps**
    <badge color="danger">4 major</badge>
  </row>
  <row justify="between">
    **Business Clarifications**
    <badge color="warning">Multiple</badge>
  </row>
  <row justify="between">
    **API Gaps**
    <badge color="danger">Across all domains</badge>
  </row>
  <row justify="between">
    **Use Case Gaps**
    <badge color="warning">6 candidates</badge>
  </row>
  <row justify="between">
    **UI Implementation**
    <badge color="warning">Admin HTML not reviewed</badge>
  </row>
</box>

ما نعطيكش Total رقمي للـ Findings في هذه المرحلة، لأن بعض المشاكل مشتركة بين أكثر من شاشة، وبعضها ما زال مجرد Clarification. جمعها حسابياً الآن يعطي رقماً مضللاً.

---

## 7. الخطوة التالية: Final Coverage Matrix

قبل ما نبدأوا بناء شاشات جديدة، يلزم نعملوا مصفوفة تربط كل عنصر في المشروع:

`Use Case → Screen → Action/Dialog → Class/Entity → Business Rule → API → UI Status`

مثال:

| Use Case | Screen | Action | Entities | API Status |
|---|---|---|---|---|
| UC29 – Gérer les agents | D7 | Create Agent | Utilisateur, Employe, Agent, Service | Gap |
| UC31 – Gérer les zones | D8 | Create/Edit Zone | ZoneGeographique | Gap |
| UC32 – Global Statistics | D9 | Export Report | Signalement, Intervention, Affectation | Gap |
| UC42 – Service Statistics | Agent Statistics | View Charts | Intervention, Signalement, Service | Gap |

هذه المصفوفة هي اللي باش تكشف:
- Use Cases اللي ما عندهاش Screen أو Action.
- Screens اللي ما عندهاش Use Case واضح.
- Entities اللي ما عندهاش تمثيل في الواجهة.
- Business Rules اللي ما عندهاش Enforcement واضح.
- Actions اللي ما عندهاش API.
- API موجودة لكن ما عندهاش UI Integration.

**Checkpoint:** D1–D9 تمت مراجعتها، والـ Cross-Document Audit الأولي بدأ. لم نغلق الـ Findings ولم نغيّر أي ملف.

المرحلة التالية هي بناء Final Coverage Matrix من كامل الـ 46 Use Cases والـ 24 Screen Templates، مع مراجعة الـ Master UI Specification الأصلي بنداً ببند، قبل إعلان اكتمال الـ Audit. <MemoryCite />

## You

abda

## ChatGPT

# CiviTrack – Final Coverage Matrix

باش نعملوا المطابقة بطريقة قابلة للتدقيق، نقسموا الـ 46 Use Cases إلى مجموعات، ونربطوا كل مجموعة بالـ Screen Template والـ Actions والـ Entities والـ API Status.

نبدأوا بـ **UC01–UC21: Public Space + Citizen Space**. ما نخلطوش بين Use Case وScreen، لأن عدة Use Cases تنجم تتنفّذ داخل نفس الشاشة.

## 1. Public Space – UC01 إلى UC10

| UC | Use Case | Screen Template | Action / Component | Entities |
|---|---|---|---|---|
| UC01 | Consulter la carte publique | Public Map | Map View | Signalement, ZoneGeographique |
| UC02 | Filtrer les signalements | Public Map | Filters | Signalement |
| UC03 | Consulter les détails d'un signalement | Public Report Details | Details View | Signalement, PieceJointe, HistoriqueStatut |
| UC04 | Créer un signalement | Create Report Wizard | Wizard | Signalement |
| UC05 | Localiser le problème | Create Report Wizard | Location Step / Map | Signalement, ZoneGeographique |
| UC06 | Confirmer l'envoi | Create Report Wizard | Confirmation Action | Signalement, HistoriqueStatut |
| UC07 | Ajouter des photos | Create Report Wizard | Attachment Upload | PieceJointe |
| UC08 | Répondre au questionnaire | Create Report Wizard | Questionnaire Step | Signalement, TypeProbleme |
| UC09 | Suivre un signalement anonyme | Anonymous Tracking | Tracking Form | Signalement |
| UC10 | Vérifier les identifiants de suivi | Anonymous Tracking | Reference + Secret Code Verification | Signalement |

<FileCite ref_id="turn5file0" /> <FileCite ref_id="turn5file6" />

### ملاحظات المطابقة

- UC01 وUC02 في Public Map، وUC02 هي Filter Action وليست Screen مستقلة.
- UC03 هي Public Report Details، وما نخلطوهاش مع Shared Report Details الخاصة بالمستخدمين المسجلين.
- UC04–UC08 كلهم داخل Create Report Wizard. Questionnaire مجرد Step.
- UC07 اختياري، وهذا ممثل بعلاقة `extend`.
- UC09 يتطلب UC10 للتحقق من Reference وSecret Code.
- UC06 هو تأكيد إرسال Signalement، موش Confirmation متاع Resolution.

<badge color="warning">Finding P-01</badge> **Public Report Details vs Shared Report Details**

يلزم الحفاظ على الفرق بين النسخة العامة والنسخة المحمية:

- Public: معلومات مسموح بعرضها للزوار.
- Citizen: معلومات تخص صاحب Signalement وصلاحياته.
- Agent: تفاصيل Signalement ضمن Service متاعه.
- Admin: تفاصيل مع صلاحيات الإدارة.

نفس الـ Entity، لكن Permissions وActions مختلفة.

## 2. Citizen Space – UC11 إلى UC21

| UC | Use Case | Screen Template | Action / Component | Entities |
|---|---|---|---|---|
| UC11 | S'inscrire | Inscription | Registration Form | Utilisateur, Citoyen |
| UC12 | Se connecter | Connexion | Login Form | Utilisateur |
| UC13 | Gérer son profil | Profile | Profile Information | Utilisateur, Citoyen |
| UC14 | Gérer ses préférences de notification | Profile | Notification Preferences Tab | Citoyen |
| UC15 | Consulter son historique | My Reports | Reports List | Signalement |
| UC16 | Lier un signalement anonyme à son compte | My Reports / Linking Flow | Link Report Action | Signalement, Citoyen |
| UC17 | Ajouter un commentaire | Shared Report Details | Comments Section | Commentaire, Signalement, Utilisateur |
| UC18 | Confirmer la persistance d'un problème | Shared Report Details | Confirmation Action | Confirmation, Signalement, Citoyen |
| UC19 | Contester la résolution | Shared Report Details | Contestation Dialog | Contestation, Signalement, Citoyen |
| UC20 | Ajouter une photo actualisée | Shared Report Details | Photo Upload | PieceJointe, Signalement |
| UC21 | Consulter ses notifications | Notifications Center | Notification List | Notification, Utilisateur |

<FileCite ref_id="turn5file1" /> <FileCite ref_id="turn5file5" />

### ملاحظات المطابقة

**UC13 + UC14**

نفس Profile Screen، لكن UC14 موجودة في Notification Preferences Tab. Security Settings أيضاً Tab في Profile، لكن ما عندهاش UC مستقلة حالياً.

**UC17–UC20**

أربع وظائف داخل Shared Report Details:

- Comments.
- Confirmation of persistence.
- Contestation.
- Updated Photo.

ما نضيفوش أربع Screens جديدة.

**UC16 – Anonymous Linking**

<badge color="warning">Workflow Verification</badge>

الـ Use Case موجود ويرتبط بـ UC10 عبر `include`. لكن يلزم الـ UI يوفّر Action واضحة بعد نجاح التحقق، تسمح بربط Signalement بالحساب.

ما يكفيش أن المستخدم يكتب Reference وSecret Code ويشوف تفاصيل التقرير فقط. الربط الفعلي بالحساب هو نتيجة UC16.

**UC18 – Withdraw Confirmation**

<badge color="warning">Business Rule Verification</badge>

الـ Use Case الحالي يمثل تأكيد استمرار المشكلة. لكن حسب القرار السابق، يلزم التحقق من إمكانية سحب التأكيد، ومن شروطها، وهل هي Action إضافية داخل UC18 أو Alternative Flow.

## 3. Public + Citizen Coverage Summary

<box border radius="lg" padding={3} gap={3}>
  <title size="xl" color="default">21 Use Cases</title>
  <row justify="between">
    **Public Space**
    **UC01–UC10**
  </row>
  <box background="surface-tertiary" radius="full" height="9px" clip>
    <box background="#2878C8" width="47.62%" height="9px" radius="full"/>
  </box>
  <row justify="between">
    **Citizen Space**
    **UC11–UC21**
  </row>
  <box background="surface-tertiary" radius="full" height="9px" clip>
    <box background="#20A69A" width="52.38%" height="9px" radius="full"/>
  </box>
  <divider color="subtle"/>
  **Coverage assessment**
  - 21/21 Use Cases mapped to a Screen or Action.
  - No additional Screen required by these Use Cases.
  - UC16 linking workflow needs explicit UI verification.
  - UC18 withdrawal behavior needs business-rule verification.
  - UC13/14 and UC17/18/19/20 are correctly grouped into existing templates.
</box>

## 4. Cross-check with the 24 Screen Templates

هذه المطابقة تخص الجزء الأول فقط، وما تعنيش أن كل الـ Screens تمت مراجعتها تقنياً.

| Screen Template | Coverage |
|---|---|
| Public Map | UC01, UC02 |
| Public Report Details | UC03 |
| Create Report Wizard | UC04–UC08 |
| Anonymous Tracking | UC09, UC10 |
| Inscription | UC11 |
| Connexion | UC12 |
| Profile | UC13, UC14 |
| My Reports | UC15, UC16 |
| Shared Report Details | UC17–UC20 |
| Notifications Center | UC21 |

**Application Shell** يبقى Architecture Component منفصل، وليس Use Case أو Screen Template إضافية.

## 5. Findings المسجلة في هذه المرحلة

| ID | Finding | الحالة |
|---|---|---|
| P-01 | Public / Citizen / Agent / Admin Report Details permissions | Verification |
| P-02 | Anonymous linking must finish with account association | Verification |
| P-03 | Withdrawal of resolution confirmation | Business Rule Gap |
| P-04 | Security Settings has no explicit UC | Coverage Review |
| P-05 | Registration API missing in backend baseline | API Gap |
| P-06 | Anonymous Tracking API missing | API Gap |
| P-07 | Profile and notification preferences APIs missing | API Gap |
| P-08 | Comments, confirmations, contestations and uploads APIs missing | API Gap |

ما زلنا ما نعتبروش P-04 نقصاً مؤكداً: Security Settings تنجم تكون جزءاً من UC13، حسب الوظائف النهائية المطلوبة فيها.

---

**Checkpoint:** UC01–UC21 تمت مطابقتها مع الـ Screen Templates والـ Actions والـ Entities. ما فما حتى تغيير في الملفات.

التالي: **UC22–UC33 – Admin Coverage**، مع التحقق من Validate, Reject, Duplicate, Assign, Transfer, Services, Agents, Zones, Contestations وDashboard، وبالأخص الفرق بين UC32 واسم الشاشة D9 الذي سبق أن حصل فيه خلط في المراجعة. <MemoryCite />

## You

abda

## ChatGPT

نكمل من الـcheckpoint مباشرة: **Final Coverage Matrix، الجزء الثاني: UC22–UC33، Admin Coverage**.

باش نربط كل Use Case بالـScreen أو Action/Dialog المناسب، ونوضح الـClass Diagram entities المستعملة، وأي نقص في الـUI أو الـAPI أو الـUML. ما نبدّل حتى ملف أو كود أثناء الـaudit.

## 1. Admin Coverage Matrix: UC22–UC33

أول حاجة، ثبّتُّ الـnumbering من **CiviTrack Use Case Diagram**. والنتيجة المهمة: UC32 هي معالجة Contestation، وUC33 هي Dashboard. الـGlobal Statistics هي D9، لكنها ليست UC مستقلة في الـUse Case Diagram الحالي. <FileCite ref_id="turn8file4" />

| UC | Use Case officiel | Screen / Action / Dialog | Class Diagram entities |
|---|---|---|---|
| **UC22** | Consulter les signalements en attente | **D2 All Reports** → Tab `Validation Queue` | Signalement, HistoriqueStatut, PieceJointe |
| **UC23** | Valider un signalement | D2 → Action `Validate` → Dialog `Validate Report` | Signalement, HistoriqueStatut, Administrateur |
| **UC24** | Définir la priorité | Included in UC23 → Priority selection inside validation flow / `Set Priority` | Signalement, Priorité |
| **UC25** | Rejeter un signalement | D2 → Action `Reject` → Dialog `Reject Report` | Signalement, HistoriqueStatut, Administrateur |
| **UC26** | Déclarer un doublon | D2 → Action `Mark Duplicate` → Dialog `Mark Duplicate` | Signalement, HistoriqueStatut |
| **UC27** | Affecter un signalement à un service | **D4 Assignments Management** → Dialog `Assign Service` | Signalement, Affectation, Service |
| **UC28** | Gérer les services | **D6 Services Management** → Services List / Details | Service |
| **UC29** | Gérer les agents | **D7 Agents Management** → Create / Edit / Activate / Deactivate / Details | Utilisateur, Employe, Agent, Service |
| **UC30** | Gérer les compétences des services | D6 → Tab `Competencies` | Service, CompetenceService, TypeProbleme |
| **UC31** | Gérer les zones géographiques | **D8 Geographic Zones Management** | ZoneGeographique, Service, Signalement |
| **UC32** | Traiter une contestation | **D5 Contestations Management** → Dialog `Review Contestation` | Contestation, Signalement, Citoyen, Administrateur |
| **UC33** | Consulter le tableau de bord global | **D1 Admin Dashboard** | Signalement, HistoriqueStatut, Affectation, Intervention, Contestation |

*Note:* Les entités citées représentent les données métier impliquées. Elles ne signifient pas que chaque classe doit avoir une relation directe avec l'écran ou l'action.

### 2. Vérification des relations Use Cases

Il y a un point UML important :

<box border radius="lg" padding={3} gap={2}>
  **UC23 → UC24**

  <badge color="success">Relation existante</badge>
  `Valider un signalement` inclut obligatoirement `Définir la priorité`.

  C'est cohérent avec le cahier de conception : l'administrateur doit définir la priorité définitive lors du processus de validation. <FileCite ref_id="turn8file4" /> <FileCite ref_id="turn10file4" />
  <divider color="subtle"/>
  **UC22 → UC23 / UC25 / UC26**

  Les actions Validate, Reject et Mark Duplicate sont disponibles depuis la Validation Queue. Elles sont des actions liées à la consultation des signalements en attente.

  <badge color="warning">Clarification UML</badge>
  Le diagramme ne représente pas explicitement ces relations comme `extend`. Ce n'est pas forcément bloquant, mais la relation entre consultation et décisions administratives pourrait être mieux explicitée.
</box>

### 3. Vérification des 8 écrans Admin

| Screen | UC associé | Résultat |
|---|---|---|
| D1 Admin Dashboard | UC33 | <badge color="success">Mapped</badge> |
| D2 All Reports | UC22–UC26 | <badge color="success">Mapped</badge> |
| D3 Report Details (Admin variant) | UC23–UC26, selon l'action | <badge color="success">Mapped</badge> |
| D4 Assignments Management | UC27 | <badge color="success">Mapped</badge> |
| D5 Contestations Management | UC32 | <badge color="success">Mapped</badge> |
| D6 Services Management | UC28, UC30 | <badge color="success">Mapped</badge> |
| D7 Agents Management | UC29 | <badge color="success">Mapped</badge> |
| D8 Geographic Zones Management | UC31 | <badge color="success">Mapped</badge> |
| D9 Global Statistics | Aucun UC Admin dédié | <badge color="warning">UC Gap</badge> |

Attention au comptage : D3 est une variante Admin de Report Details, pas un neuvième écran Admin autonome. Le groupe Admin conserve donc **8 Screen Templates**.

### 4. Findings et écarts identifiés

<box border radius="lg" padding={3} gap={3}>
  **ADM-01 · Global Statistics sans Use Case dédié**

  <badge color="danger">Gap confirmé</badge>

  D9 Global Statistics est défini comme un écran indépendant dans le Master UI Specification. Il possède ses propres filtres, KPI, graphiques et export.

  Mais UC33 correspond à `Consulter le tableau de bord global`, donc à D1 Admin Dashboard.

  **Conclusion :** D9 ne doit pas être artificiellement rattaché à UC33. Il manque un Use Case explicite, par exemple `Consulter les statistiques globales`.

  Ce serait une clarification à apporter au Use Case Diagram, pas une modification à effectuer maintenant.
  <divider color="subtle"/>
  **ADM-02 · Transfert d'affectation absent du Use Case Diagram**

  <badge color="warning">Use Case Gap</badge>

  Le cahier exige le transfert d'un signalement vers un autre service, la clôture de l'ancienne Affectation et la création d'une nouvelle Affectation.

  UC27 couvre l'affectation initiale, mais ne nomme pas explicitement le transfert.

  Proposition de clarification : `Transférer un signalement vers un autre service`.
  <FileCite ref_id="turn10file4"/>
  <divider color="subtle"/>
  **ADM-03 · Consultation de l'historique des affectations**

  <badge color="warning">Use Case Gap</badge>

  Le cahier demande explicitement la consultation des affectations en cours et de leur historique.

  D4 possède déjà le dialog `View Assignment History`, mais aucun UC dédié ne représente cette consultation.

  Proposition : `Consulter l'historique des affectations`.
  <FileCite ref_id="turn10file4"/>
  <divider color="subtle"/>
  **ADM-04 · Validation, rejet et doublons**

  <badge color="success">Functional coverage</badge>

  Les trois décisions sont représentées dans le diagramme. Le cahier exige également que les décisions administratives soient enregistrées et traçables.

  Il faut donc conserver leur historique dans `HistoriqueStatut` et ne pas traiter les dialogs comme de simples confirmations visuelles.
  <FileCite ref_id="turn10file4"/>
  <divider color="subtle"/>
  **ADM-05 · Geographic Zones et données géographiques**

  <badge color="warning">UML Gap déjà identifié</badge>

  D8 nécessite des limites géographiques exploitables sur une carte. La classe `ZoneGeographique` ne possède pas actuellement d'attribut Geometry/Polygon/MultiPolygon dans le modèle audité.

  Le besoin UI est plus avancé que la structure UML actuelle.
  <divider color="subtle"/>
  **ADM-06 · API Coverage**

  <badge color="warning">API Gaps</badge>

  Les opérations Admin suivantes restent à couvrir côté API : dashboard, listing global des signalements, affectations/transferts/historique, contestations, services/compétences, agents, zones et statistiques globales.

  Ces éléments restent des API gaps documentés. Aucun changement backend n'est demandé.
</box>

## 5. Résultat UC22–UC33

<box border radius="lg" padding={3} gap={2}>
  <row justify="between">
    **12 Use Cases vérifiés**
    <badge color="success">12/12 mappés</badge>
  </row>
  <row justify="between">
    Screen Templates Admin
    **8**
  </row>
  <row justify="between">
    Dialogs / actions
    **Plusieurs, sans nouveaux écrans**
  </row>
  <row justify="between">
    Use Case Gaps identifiés
    **3**
  </row>
  <row justify="between">
    UML Gaps déjà identifiés
    **Zone Geometry**
  </row>
  <row justify="between">
    API Gaps
    **À documenter**
  </row>
  <divider color="subtle"/>
  **Décision :** Admin Coverage est mappé, mais reste avec des findings ouverts. D9 Global Statistics doit rester distinct de D1 Admin Dashboard.
</box>

Le point de vigilance principal est donc le suivant : le diagramme possède 12 UC Admin, mais le Master UI Specification décrit aussi une capacité de statistiques globales qui n'a pas de UC propre. C'est une incohérence de couverture documentaire, pas un problème de nombre d'écrans.

**Checkpoint suivant : UC34–UC42, Agent Coverage.** <MemoryCite />

## You

abda

## ChatGPT

نكمل بـ **Final Coverage Matrix، الجزء الثالث: UC34–UC42، Agent Coverage**.

هنا نتحقق من تغطية أعمال الـAgent: consultation des signalements du service، gestion des interventions، photos et travaux réalisés، statistiques du service. ونفرّق بين الـUse Cases الموجودة فعلاً والـActions/Dialogs التابعة ليها.

## 1. Agent Coverage Matrix: UC34–UC42

Les intitulés ci-dessous sont ceux du Use Case Diagram CiviTrack, vérifiés dans le fichier source. <FileCite ref_id="turn11file0" />

| UC | Use Case officiel | Screen / Action / Dialog | Class Diagram entities |
|---|---|---|---|
| **UC34** | Consulter les signalements de son service | **A2 Service Reports** → Search, Filter, Sort, Open Details | Agent, Employe, Service, Signalement, Affectation |
| **UC35** | Programmer une intervention | **A3 Interventions** → Action Schedule → Dialog `Schedule Intervention` | Intervention, Affectation, Agent |
| **UC36** | Démarrer une intervention | A4 Intervention Details → Action Start → Dialog `Start Intervention` | Intervention, Agent |
| **UC37** | Reporter une intervention | A4 Intervention Details → Action Postpone → Dialog `Postpone Intervention` | Intervention, Agent |
| **UC38** | Annuler une intervention | A4 Intervention Details → Action Cancel → Dialog `Cancel Intervention` | Intervention, Agent |
| **UC39** | Terminer une intervention | A4 Intervention Details → Action Finish → Dialog `Finish Intervention` | Intervention, Agent, Affectation |
| **UC40** | Enregistrer les travaux réalisés | Included in UC39 → Work Description / Observations | Intervention |
| **UC41** | Ajouter des photos après intervention | A4 Intervention Details → Add After Photos | Intervention, PieceJointe |
| **UC42** | Consulter les statistiques de son service | **A5 Service Statistics** → Filters, KPIs, Charts | Signalement, Affectation, Intervention, Service |

**A1 Agent Dashboard** est le point d'entrée et de synthèse de l'espace Agent. Il regroupe les informations utiles et les raccourcis vers les autres fonctionnalités, mais le diagramme ne possède pas de UC distinct intitulé « Consulter le tableau de bord Agent ».

## 2. Vérification des 5 Agent Screen Templates

| Screen | Fonctionnalités couvertes | Résultat |
|---|---|---|
| A1 Agent Dashboard | Assigned Reports, Pending Interventions, Scheduled Work, Active Interventions | <badge color="success">Structure définie</badge> |
| A2 Service Reports | Consultation des signalements du service, recherche et filtres | <badge color="success">UC34</badge> |
| A3 Interventions | List / Calendar, programmation et suivi des interventions | <badge color="success">UC35</badge> |
| A4 Intervention Details | Démarrer, reporter, annuler, terminer, travaux, photos, historique | <badge color="success">UC36–UC41</badge> |
| A5 Service Statistics | Statistiques du service, filtres, KPI et graphiques | <badge color="success">UC42</badge> |

Les cinq templates sont cohérents avec le périmètre Agent décrit dans le Master UI Specification.

## 3. Vérification des relations UML

<box border radius="lg" padding={3} gap={2}>
  **UC39 → UC40**

  <badge color="success">Include existant</badge>

  `Terminer une intervention` inclut obligatoirement `Enregistrer les travaux réalisés`.

  C'est cohérent : la clôture de l'intervention doit enregistrer les travaux effectués.
  <divider color="subtle"/>
  **UC41 → UC39**

  <badge color="success">Extend existant</badge>

  L'ajout des photos après intervention est facultatif.

  Il ne doit donc pas être obligatoire pour terminer une intervention.
  <divider color="subtle"/>
  **UC35 → UC36**

  <badge color="warning">Séquence métier à préciser</badge>

  Programmer une intervention et la démarrer sont deux opérations distinctes.

  Une intervention programmée doit pouvoir rester dans l'état `PLANIFIEE` jusqu'à son démarrage.
</box>

## 4. Contrôle des règles métier et des entités

C'est ici que plusieurs contraintes importantes doivent rester visibles dans l'interface.

### A. Restriction par Service

Chaque Agent appartient à un seul Service et ne peut consulter que les signalements affectés à ce Service.

Conséquences :
- A2 ne doit jamais afficher les signalements d'un autre Service.
- A1 doit utiliser les données du Service de l'Agent connecté.
- A3 et A4 ne doivent pas permettre d'intervenir sur un dossier extérieur à ce Service.
- L'Agent responsable d'une Intervention doit appartenir au Service associé à son Affectation.

<FileCite ref_id="turn12file4" />

### B. Cycle de vie d'une Intervention

Les statuts définis dans le modèle sont :

| Statut | Signification |
|---|---|
| `PLANIFIEE` | Intervention programmée |
| `EN_COURS` | Intervention démarrée |
| `TERMINEE` | Travaux terminés |
| `ANNULEE` | Intervention annulée |
| `REPORTEE` | Intervention reportée |

Les actions UI doivent respecter les transitions métier. Par exemple, une intervention déjà annulée ne doit pas proposer normalement l'action Start.

### C. Règle critique : Intervention ≠ Résolution

<box border={{size:1,color:"#D97706"}} radius="lg" padding={3} gap={2}>
  <row align="center" gap={2}>
    <icon name="alert-triangle" color="warning" size="lg"/>
    **Règle métier obligatoire**
  </row>
  Terminer une intervention ne change pas automatiquement le statut du Signalement vers `RESOLU`.

  La résolution est une décision métier distincte.

  Il ne faut donc jamais afficher une confirmation automatique du type « Signalement résolu » simplement parce que l'Agent a terminé ses travaux.
</box>

<FileCite ref_id="turn12file4" />

### D. Historique et pièces jointes

Le cahier exige :
- Historique des interventions.
- Enregistrement des travaux réalisés.
- Observations.
- Photos avant et après intervention.

Le Master prévoit déjà l'Historique dans Intervention Details et les actions d'ajout de photos.

Une précision : UC41 ne couvre que les photos après intervention. Les photos avant intervention sont bien demandées par le cahier, mais ne disposent pas d'un Use Case indépendant. Elles doivent rester une action de l'écran Intervention Details, sans créer un écran supplémentaire.

<FileCite ref_id="turn12file4" />

## 5. Findings identifiés

<box border radius="lg" padding={3} gap={3}>
  **AG-01 · Agent Dashboard sans UC dédié**

  <badge color="warning">Clarification</badge>

  A1 est défini comme un Screen Template, mais aucun UC explicite ne représente la consultation du dashboard Agent.

  Ce n'est pas obligatoirement un manque fonctionnel : il peut rester un point d'entrée regroupant UC34 et les informations des interventions.

  <divider color="subtle"/>
  **AG-02 · Historique des interventions**

  <badge color="warning">Use Case Gap potentiel</badge>

  Le cahier demande explicitement la consultation de l'historique des interventions. A4 prévoit cette fonctionnalité, mais UC34–UC42 ne contient pas de UC dédié.

  Proposition : `Consulter l'historique des interventions`.

  <divider color="subtle"/>
  **AG-03 · Photos avant intervention**

  <badge color="warning">Couverture UC incomplète</badge>

  Le cahier demande des photos avant ou après intervention. UC41 ne couvre explicitement que les photos après intervention.

  Ajouter la possibilité de joindre les photos avant intervention dans A4, sans nouveau Screen Template.

  <divider color="subtle"/>
  **AG-04 · Séquence des statuts**

  <badge color="warning">Clarification métier</badge>

  Il faut définir précisément les transitions autorisées entre `PLANIFIEE`, `EN_COURS`, `REPORTEE`, `ANNULEE` et `TERMINEE`, notamment après un report ou une annulation.

  <divider color="subtle"/>
  **AG-05 · Agent / Service / Affectation**

  <badge color="success">Règle identifiée, UML à surveiller</badge>

  Le modèle doit garantir que l'Agent responsable appartient au Service de l'Affectation.

  Le problème de multiplicité `Service–Employe` identifié dans D6/D7 reste ouvert. Il ne faut pas le considérer comme corrigé.

  <divider color="subtle"/>
  **AG-06 · API Coverage**

  <badge color="warning">API Gaps</badge>

  APIs à couvrir :
  - Agent Dashboard.
  - Service Reports.
  - Interventions List / Details.
  - Schedule / Start / Postpone / Cancel / Finish.
  - Work Description / Observations.
  - Photo Upload.
  - Intervention History.
  - Service Statistics.
</box>

## 6. Résultat UC34–UC42

<box border radius="lg" padding={3} gap={2}>
  <row justify="between">
    **Use Cases vérifiés**
    **9**
  </row>
  <row justify="between">
    UC associés aux écrans/actions
    **9**
  </row>
  <row justify="between">
    Agent Screen Templates
    **5**
  </row>
  <row justify="between">
    Use Case gaps / clarifications
    **3 principaux**
  </row>
  <row justify="between">
    Règles métier critiques
    **Identifiées**
  </row>
  <divider color="subtle"/>
  <badge color="warning">Reviewed – Open Findings</badge>
  **Agent Coverage est cohérent dans sa structure**, mais l'historique des interventions, les photos avant intervention et certaines transitions de statuts doivent être clarifiés.
</box>

Aucun fichier, écran ou backend n'a été modifié.

---

## Prochaine étape : UC43–UC46

Il reste le dernier groupe du Use Case Diagram :

- UC43 : Envoyer une notification.
- UC44 : Envoyer une notification par email.
- UC45 : Envoyer une notification par SMS.
- UC46 : Charger les données cartographiques.

Ce groupe est différent : il concerne surtout les événements métier, les intégrations externes et les API, plutôt que de nouveaux écrans.

## You

abda

## ChatGPT

نكمل بآخر مجموعة من الـUse Case Diagram: **UC43–UC46، Notifications & External Integrations**.

الجزء هذا مختلف عن Public/Citizen/Admin/Agent: ما يعرّفش مجموعة Screens جديدة، بل يغطّي الخدمات اللي تخدم في الخلفية، وتربط الأحداث métier بالإشعارات والـcartographie.

## 1. Coverage Matrix: UC43–UC46

الـUse Case Diagram يعطي الأسماء والعلاقات التالية بشكل صريح. <FileCite ref_id="turn13file7" />

| UC | Use Case officiel | UI / Integration | Entities / composants |
|---|---|---|---|
| **UC43** | Envoyer une notification | Backend event handling، بدون Screen مستقل | Notification, Utilisateur, Signalement, Intervention |
| **UC44** | Envoyer une notification par email | Email integration | Notification, EmailService |
| **UC45** | Envoyer une notification par SMS | SMS integration | Notification, SmsGateway |
| **UC46** | Charger les données cartographiques | Public Map + Wizard Location Step | OSMService, données cartographiques |

ملاحظة: `EmailService`, `SmsGateway` و`OSMService` هي acteurs/services externes في Use Case Diagram، وليست بالضرورة Domain Classes في Class Diagram.

## 2. UC43: Notification System

<badge color="success">Mapped to existing UI</badge>

UC43 ما عندوش شاشة مستقلة. هو خدمة داخلية تتنفّذ عند حصول أحداث métier.

الـUI المرتبط به:

- **Notifications Center:** UC21، لعرض الإشعارات.
- **Profile → Notification Preferences:** UC14، لإدارة تفضيلات المواطن.
- Notification deep links: فتح Signalement أو Intervention المرتبطة بالإشعار.

حسب Cahier de conception، النظام مطالب بإرسال إشعارات عند التغييرات الرئيسية المتعلقة بالـSignalements، وإعلام المواطنين بالقرارات الإدارية وتطور التدخلات. كل Notification لازم يكون عندها destinataire محدد، ويمكن ربطها بـSignalement أو Intervention. <FileCite ref_id="turn13file8" />

**Entities المطلوبة:**

| Entity | الدور |
|---|---|
| Notification | محتوى الإشعار، التاريخ، الحالة |
| Utilisateur | المستلم |
| Signalement | ارتباط اختياري |
| Intervention | ارتباط اختياري |

### Findings

- **NT-01:** لازم كل Notification يكون عندها destinataire واحد بالضبط. <badge color="success">Rule defined</badge>
- **NT-02:** ارتباط Notification بـSignalement أو Intervention اختياري. <badge color="success">Rule defined</badge>
- **NT-03:** يلزم تحديد الأحداث التي تطلق الإشعارات بالتفصيل، وليس فقط عبارة «principaux changements». <badge color="warning">Clarification</badge>
- **NT-04:** يلزم تحديد سلوك الإشعار عند فشل الإرسال، وإعادة المحاولة، ومنع التكرار. <badge color="warning">Clarification</badge>
- **NT-05:** يلزم التأكد أن تفضيلات المواطن تُحترم لكل قناة إرسال. <badge color="success">Rule defined</badge>

## 3. UC44 وUC45: Email & SMS

<badge color="success">External integrations mapped</badge>

الـUse Case Diagram يحدد العلاقات:

<box border radius="lg" padding={3} gap={2}>
  **UC43 · Envoyer une notification**

  <box padding={2} background="surface-secondary" radius="md" align="center">
    Notification interne
  </box>
  <row justify="center">
    <icon name="arrow-down" color="secondary" size="lg"/>
  </row>
  <grid columns={2} gap={2}>
    <grid-item>
      <box border radius="md" padding={2} gap={1}>
        **UC44**

        Email

        <text color="secondary" size="xs">EmailService</text>
        <badge color="success">Extend</badge>
      </box>
    </grid-item>
    <grid-item>
      <box border radius="md" padding={2} gap={1}>
        **UC45**

        SMS

        <text color="secondary" size="xs">SmsGateway</text>
        <badge color="success">Extend</badge>
      </box>
    </grid-item>
  </grid>
  <caption>UC44 وUC45 يتنفذوا بشروط، موش بالضرورة مع كل Notification.</caption>
</box>

الـconditions الموجودة في diagram:
- Email: إذا القناة مفعّلة ومقبولة.
- SMS: إذا القناة مفعّلة ومقبولة.

### Findings

| ID | Finding | Status |
|---|---|---|
| NT-06 | Email integration موجودة في Use Case Diagram | <badge color="success">Mapped</badge> |
| NT-07 | SMS integration موجودة في Use Case Diagram | <badge color="success">Mapped</badge> |
| NT-08 | Configuration وcredentials متاع الخدمات الخارجية | <badge color="warning">Technical clarification</badge> |
| NT-09 | Gestion des erreurs وdelivery status | <badge color="warning">Clarification</badge> |
| NT-10 | احترام تفضيلات كل قناة قبل الإرسال | <badge color="success">Business rule</badge> |

**مهم:** UC44 وUC45 ما يلزمهمش Screens منفصلة للمستخدم. إدارة تفضيلات الإشعارات تبقى في Profile، والإرسال يتم من النظام.

## 4. UC46: Cartographic Integration

<badge color="success">Mapped to existing UI</badge>

الـUse Case Diagram يربط UC46 باثنين من الـUse Cases:

- UC01 Consulter la carte publique.
- UC05 Localiser le problème.

والعلاقات هي `include`، يعني تحميل البيانات cartographiques جزء من تنفيذ هالوظائف.

حسب Cahier de conception:
- الخريطة مبنية على OpenStreetMap.
- عرض الخريطة تفاعلي.
- تحديد موقع المشكلة أثناء إنشاء Signalement.
- عرض Signalements validés فقط على الخريطة العامة.
- إمكانية تصفية Signalements حسب معايير مختلفة. <FileCite ref_id="turn13file8" />

**Architecture المحددة في diagram:**

`OpenStreetMap → Leaflet → JavaFX WebView`

### Findings

| ID | Finding | Status |
|---|---|---|
| MAP-01 | Public Map مرتبطة بـUC46 | <badge color="success">Mapped</badge> |
| MAP-02 | Wizard Location Step مرتبطة بـUC46 | <badge color="success">Mapped</badge> |
| MAP-03 | إظهار Signalements validés فقط | <badge color="success">Rule defined</badge> |
| MAP-04 | Loading / Error / Offline map states | <badge color="warning">UI clarification</badge> |
| MAP-05 | حدود المناطق الجغرافية Geometry | <badge color="warning">UML Gap</badge> |
| MAP-06 | D8 Geographic Zones Management تحتاج خريطة لإدارة المناطق | <badge color="warning">Integration clarification</badge> |

النقطة الأخيرة مهمة: D8 يستعمل خريطة لإدارة Geographic Zones، لكن علاقة UC46 في Use Case Diagram مربوطة فقط بـUC01 وUC05. يلزم توضيح هل D8 يستعمل نفس خدمة cartographie أو يحتاج عملية إضافية في diagram.

---

## 5. النتيجة النهائية UC43–UC46

<box border radius="lg" padding={3} gap={2}>
  <row justify="between">
    Use Cases
    **4**
  </row>
  <row justify="between">
    Screens جديدة مطلوبة
    **0**
  </row>
  <row justify="between">
    Existing UI destinations
    **4**
  </row>
  <row justify="between">
    External integrations
    **3**
  </row>
  <row justify="between">
    Open clarifications / gaps
    **9**
  </row>
  <divider color="subtle"/>
  <badge color="warning">Reviewed – Open Findings</badge>
  الـUse Cases متغطية من ناحية البنية، لكن تفاصيل التشغيل والأخطاء والـintegration تحتاج توضيح.
</box>

## 6. Final Coverage Audit: UC01–UC46

توا وصلنا لنهاية الـ46 Use Cases.

| Coverage Group | UC range | Result |
|---|---:|---|
| Public | UC01–UC10 | Reviewed |
| Citizen | UC11–UC21 | Reviewed |
| Admin | UC22–UC33 | Reviewed |
| Agent | UC34–UC42 | Reviewed |
| Notifications & Integrations | UC43–UC46 | Reviewed |
| **Total** | **UC01–UC46** | **First-pass complete** |

هذا لا يعني أن كل المتطلبات مقبولة نهائياً. ما زالت عندنا findings مفتوحة، خاصة:
- Global Statistics بدون UC مستقل.
- Transfer وAssignment History بدون UC مستقلين.
- Intervention History وPhotos Before Intervention.
- UML multiplicities وGeographic Geometry.
- API coverage.
- Notification delivery وMap error states.

**المرحلة المنطقية التالية هي Class Diagram Coverage Audit:** نأخذ كل Class في النموذج ونربطه بالـUse Cases والـScreens والـActions والـAPI، ونكشف أي Class ما عندهاش استعمال واضح أو أي وظيفة ما عندهاش Entity تدعمها.

ما تبدّل حتى ملف أو backend خلال الـaudit. <MemoryCite />

## You

abda

## ChatGPT

نبدأ توا **Class Diagram Coverage Audit**، ونحافظ على نفس القاعدة: ما نبدّل حتى Class ولا Association ولا Backend أثناء المراجعة.

باش تكون المراجعة دقيقة، نمشيو Class par Class ونربطو كل واحدة بـ:
1. الـUse Cases اللي تستعملها.
2. الـScreens والـActions المرتبطة بيها.
3. الـAttributes والـMethods المطلوبة وظيفياً.
4. الـAssociations والـMultiplicity والـBusiness Constraints.
5. أي Class زايدة، ناقصة، أو ما عندهاش استعمال واضح.

## 1. Inventaire initial du Class Diagram

استخرجت الـDiagramme de classes من صفحة 14 المطبوعة في الـCahier de conception. النموذج يحتوي على:

- **17 Business Classes**
- **2 Interfaces**
- **11 Enumerations**
- Associations وMultiplicity وBusiness Constraints.

المصدر: Figure 2، Diagramme de classes final consolidé. <FileCite ref_id="turn14file0" />

باش ما نخلطوش كل شيء في مراجعة واحدة، نقسموه إلى مجموعات métier.

<box border radius="lg" padding={3} gap={3}>
  **تقسيم المراجعة**
  <list connector="solid" marker="number" gap={2}>
    <list-item>
      **Identité et utilisateurs**

      Utilisateur, Citoyen, Employe, Agent, Administrateur
      <badge color="info">نبدأ هنا</badge>
    </list-item>
    <list-item>
      **Signalements et participation**

      Signalement, Confirmation, Contestation, HistoriqueStatut, Commentaire, PieceJointe
    </list-item>
    <list-item>
      **Organisation et interventions**

      Service, CompetenceService, Affectation, Intervention
    </list-item>
    <list-item>
      **Notifications et géographie**

      Notification, ZoneGeographique
    </list-item>
    <list-item>
      **Interfaces et Enumerations**

      Validable, deuxième interface, 11 enums
    </list-item>
  </list>
</box>

## 2. Groupe 1: Identité et utilisateurs

### A. Utilisateur

<badge color="success">Core Class</badge>

**Attributes:**
- id
- nom
- prenom
- email `{unique}`
- telephone
- motDePasse `{hash}`
- dateCreation
- actif

**Methods:**
- modifierProfil(...)
- changerMotDePasse(...)
- activerCompte()
- desactiverCompte()
- accepteCanal(canal: CanalNotification)

**Use Cases associés:**

| UC | Utilisation |
|---|---|
| UC11 | Inscription |
| UC12 | Connexion |
| UC13 | Gestion du profil |
| UC14 | Préférences de notification |
| UC21 | Consultation des notifications |

**Screens:** Inscription, Connexion, Profile, Notifications Center.

**Audit:**
- Email unique: cohérent avec l'identification du compte.
- Mot de passe hashé: cohérent avec les exigences de sécurité.
- `actif`: utile pour bloquer l'accès d'un compte désactivé.
- `accepteCanal()`: utile pour contrôler les canaux de notification.

<badge color="success">Coverage cohérente</badge>

### B. Citoyen

**Attributes:**
- adresse
- points
- rayonNotification
- notificationsInApp
- notificationsEmail
- notificationsSMS

**Methods:**
- modifierPreferences(...)
- modifierRayonNotification(rayon: double)
- accepteCanal(canal: CanalNotification)

**Use Cases associés:** UC11–UC21, principalement UC14 et UC21 pour les notifications.

**Screens:** Profile, Notification Preferences, My Reports, Report Details, Notifications Center.

**Audit:**

1. Les préférences sont cohérentes avec UC14.
2. Le rayon de notification semble lié aux notifications de proximité, mais le comportement exact doit être précisé.
3. Les trois booléens de notification correspondent aux trois canaux prévus: application, email et SMS.
4. `accepteCanal()` est redondante avec la méthode de même nom dans Utilisateur si elle n'est pas redéfinie avec un comportement spécifique.

<badge color="warning">Point à clarifier</badge>

La méthode `accepteCanal()` doit-elle être définie uniquement dans Utilisateur et héritée par Citoyen, ou redéfinie dans Citoyen pour prendre en compte ses préférences ? Il faut une seule logique métier cohérente.

### C. Employe

**Attributes:**
- matricule `{unique}`
- fonction
- dateRecrutement

Cette classe sert de niveau intermédiaire entre Utilisateur et les rôles professionnels.

**Use Cases associés indirectement:** UC22–UC42, selon que l'utilisateur est Administrateur ou Agent.

**Audit:**

- Le matricule unique est cohérent.
- La séparation des données communes de compte et des données professionnelles est logique.
- Il faut vérifier que Employe ne possède pas de méthodes déjà présentes inutilement dans Utilisateur.

### D. Agent

Agent hérite de Employe.

**Use Cases associés:** UC34–UC42.

**Screens:**
- Agent Dashboard
- Service Reports
- Interventions
- Intervention Details
- Service Statistics

**Règles métier déjà définies:**
- Chaque Agent appartient obligatoirement à un seul Service.
- L'Agent ne consulte que les Signalements de son Service.
- L'Agent responsable d'une Intervention doit appartenir au Service de l'Affectation correspondante au moment de sa création.

**Audit:**

<badge color="success">Business rules defined</badge>

Le lien obligatoire Agent–Service est indispensable. Il faut surtout vérifier que la multiplicité du diagramme reflète bien la règle « exactement un Service par Agent », car une contrainte écrite en note ne corrige pas une multiplicité incohérente.

### E. Administrateur

Administrateur hérite également de Employe.

**Use Cases associés:** UC22–UC33.

**Screens:** Admin Dashboard, All Reports, Assignments, Contestations, Services, Agents, Geographic Zones, Global Statistics.

**Règle métier:** un seul Administrateur central dans le prototype.

**Audit:**
- La contrainte d'un seul administrateur est indiquée dans le diagramme.
- Il reste à vérifier si elle est réellement garantie par l'architecture et la base de données, et pas seulement par une note UML.
- L'association Administrateur–Service doit respecter la multiplicité prévue dans le modèle.

---

## 3. Résultat du premier groupe

| Class | Use Case coverage | UI coverage |
|---|---|---|
| Utilisateur | Couvert | Couvert |
| Citoyen | Couvert | Couvert |
| Employe | Indirect | Pas de Screen propre |
| Agent | UC34–42 | 5 templates |
| Administrateur | UC22–33 | 8 templates |

**Findings ouverts:**

| ID | Sujet | Statut |
|---|---|---|
| CD-01 | Redondance potentielle de `accepteCanal()` | À clarifier |
| CD-02 | Multiplicité obligatoire Agent–Service | À vérifier |
| CD-03 | Unicité de l'Administrateur central | À vérifier techniquement |
| CD-04 | Responsabilités exactes de Employe | À clarifier |

Le fait qu'une classe n'ait pas son propre écran n'est pas un défaut: `Employe` est une classe structurelle, pas une fonctionnalité destinée directement à l'utilisateur.

**Checkpoint:** Groupe 1 analysé, sans modification du diagramme. La prochaine partie est **Signalement et participation citoyenne**, avec les six classes qui portent le cœur métier du projet. <MemoryCite />

## You

abda

## ChatGPT

نكمل بالمجموعة الثانية: **Signalement et participation citoyenne**.

هاذي أهم مجموعة في الـClass Diagram، خاطر فيها دورة حياة الـSignalement والتفاعلات متاع المواطن: confirmation, contestation, commentaires, pièces jointes وhistorique des statuts.

باش نراجع كل Class وحدها، وبعدها نراجع الـAssociations والـMultiplicity بينها. ما نعتبرش وجود Attribute في الـdiagram كافياً وحده، لازم نثبتوا اللي يخدم Use Case وقاعدة métier واضحة.

## 1. Class Signalement

<badge color="success">Core Entity</badge>

**Attributes du diagramme:**

| Attribute | Type | Rôle |
|---|---|---|
| id | int | Identifiant |
| reference | String `{unique}` | Référence publique |
| codeSuivi | String `{hash}` | Code secret de suivi |
| titre | String | Titre du problème |
| description | String | Description |
| dateCreation | LocalDateTime | Création |
| dateModification | LocalDateTime | Dernière modification |
| dateDecision | LocalDateTime `[0..1]` | Date de décision |
| typeProbleme | TypeProbleme | Catégorie |
| priorite | Priorite | Priorité |
| statut | StatutSignalement | État |
| latitude | double | Latitude |
| longitude | double | Longitude |
| adresse | String | Adresse |
| anonyme | boolean | Création anonyme |

**Methods:**
- modifierDescription(description)
- changerStatut(statut)
- definirPriorite(priorite)
- peutEtreValide()
- valider()
- rejeter()
- calculerDureeDepuisCreation()

**Use Cases associés:**

| UC | Fonctionnalité |
|---|---|
| UC01–UC03 | Carte et détails publics |
| UC04–UC08 | Création de signalement |
| UC09–UC10 | Suivi anonyme |
| UC15–UC20 | Suivi et interactions citoyennes |
| UC22–UC27 | Validation et affectation |
| UC34–UC41 | Gestion des interventions |

**Screens:** Public Map, Create Report Wizard, Anonymous Tracking, Report Details, My Reports, All Reports, Service Reports.

### Audit

- `reference` unique: nécessaire pour identifier publiquement un Signalement.
- `codeSuivi` hashé: cohérent avec la règle de sécurité.
- `anonyme`: nécessaire pour distinguer les signalements anonymes des signalements associés à un compte.
- `dateDecision`: utile pour enregistrer la décision administrative.
- `latitude` et `longitude`: nécessaires à la cartographie.

<badge color="warning">CD-05 · À clarifier</badge>

Le diagramme possède `dateModification`, mais il faut définir précisément ce qu'elle représente: dernière modification du contenu ou dernier changement de statut ?

On a déjà `HistoriqueStatut` pour tracer les changements de statut. Il faut éviter de mélanger les deux responsabilités.

<badge color="success">Business rule cohérente</badge>

Un Signalement terminé par l'Agent ne passe pas automatiquement à `RESOLU`. La résolution reste une décision métier distincte.

---

## 2. Class Confirmation

**Attributes:**
- id: int
- dateConfirmation: LocalDateTime
- commentaire: String `[0..1]`
- active: boolean

**Methods:**
- activer()
- desactiver()

**Use Case associé:**
- UC18 Confirmer la persistance d'un problème.

**Screen:** Report Details → Confirmation Action.

**Associations:**
- Un Citoyen peut effectuer plusieurs confirmations.
- Un Signalement peut recevoir plusieurs confirmations.
- Chaque Confirmation est liée à un Citoyen et à un Signalement.

**Contrainte métier:**

Une seule Confirmation active par couple Citoyen–Signalement.

<badge color="success">CD-06 · Cohérent</badge>

La présence de `active` permet de gérer l'activation et le retrait d'une confirmation sans nécessairement supprimer son historique.

**Point à clarifier:** lorsqu'un Citoyen retire sa confirmation, est-ce que la date de désactivation doit être conservée ? Le modèle contient uniquement `dateConfirmation`, pas `dateDesactivation`.

---

## 3. Class Contestation

**Attributes:**

| Attribute | Type |
|---|---|
| id | int |
| motif | String |
| dateCreation | LocalDateTime |
| statutContestation | StatutContestation |
| decisionAdmin | String `[0..1]` |
| dateDecision | LocalDateTime `[0..1]` |

**Methods:**
- estEnAttente()
- estTraitee()
- accepter(decision)
- rejeter(decision)

**Use Cases associés:**
- UC19 Contester la résolution.
- UC32 Traiter une contestation.

**Screens:**
- Citizen Report Details → Contestation Dialog.
- Admin → Contestations Management.

**Règles métier:**
- Contestation possible uniquement après le statut `RESOLU`.
- Une seule contestation en attente par Citoyen et Signalement.
- L'Administrateur prend une décision d'acceptation ou de rejet.

### Audit

<badge color="warning">CD-07 · Association à vérifier</badge>

Il faut vérifier que le diagramme représente clairement :
- le Citoyen qui crée la Contestation ;
- le Signalement concerné ;
- l'Administrateur qui traite la Contestation.

Le modèle contient `decisionAdmin`, mais ce champ textuel ne remplace pas une association avec l'Administrateur responsable de la décision.

C'est une distinction importante pour la traçabilité.

Autre point: `decisionAdmin` et `statutContestation` peuvent devenir redondants si les mêmes informations sont stockées dans les deux. Il faut définir leurs rôles respectifs.

---

## 4. Class HistoriqueStatut

**Attributes:**
- id: int
- ancienStatut: StatutSignalement
- nouveauStatut: StatutSignalement
- dateModification: LocalDateTime
- commentaire: String `[0..1]`

**Method:**
- calculerDureeDepuisModification(): Duration

**Use Cases associés:**

Presque toute la gestion des Signalements:

- UC23–UC27: décisions administratives.
- UC36–UC39: opérations liées aux interventions, selon les transitions métier.
- UC19 et UC32: contestation et décision.

**Screen:** Report Details → Status History / Timeline.

**Règle métier fondamentale:**

Le changement de statut et l'insertion de HistoriqueStatut doivent être réalisés dans une même transaction.

<badge color="success">CD-08 · Cohérent</badge>

C'est essentiel pour éviter une situation où le Signalement change de statut sans que son historique soit enregistré.

<badge color="warning">CD-09 · À clarifier</badge>

La méthode `calculerDureeDepuisModification()` doit être précisée. La durée correspond-elle au temps passé dans l'ancien statut ou au temps écoulé depuis le changement vers le nouveau statut ?

Pour calculer la durée d'un statut, il faut notamment exploiter les dates des changements successifs.

---

## 5. Class Commentaire

**Attributes:**
- id: int
- contenu: String
- dateCreation: LocalDateTime
- dateModification: LocalDateTime `[0..1]`

**Method:**
- modifierContenu(contenu: String)

**Use Case associé:**
- UC17 Ajouter un commentaire.

**Screen:** Report Details → Comments Section.

**Associations:**
- Un Signalement possède plusieurs Commentaires.
- Chaque Commentaire appartient à un Signalement.
- Chaque Commentaire possède un auteur Utilisateur.

<badge color="success">CD-10 · Décision déjà validée</badge>

On conserve `dateModification` comme seul indicateur de modification.

L'attribut redondant `modifie:boolean` a déjà été écarté. La date est suffisante pour savoir si le commentaire a été modifié et quand.

**Point à clarifier:** les commentaires peuvent-ils être supprimés, ou uniquement modifiés ? Le diagramme ne définit pas de méthode de suppression.

---

## 6. Class PieceJointe

**Attributes visibles:**
- id: int
- nomFichier: String
- cheminFichier: String
- typeFichier: TypeFichier
- categorie: CategoriePieceJointe

Les catégories prévues dans le diagramme:

- `AVANT_INTERVENTION`
- `APRES_INTERVENTION`
- `AUTRE`

**Use Cases associés:**

| UC | Fonctionnalité |
|---|---|
| UC07 | Ajouter des photos au signalement |
| UC20 | Ajouter une photo actualisée |
| UC41 | Ajouter des photos après intervention |

**Screens:**
- Create Report Wizard → Upload.
- Report Details → Photo Upload.
- Intervention Details → Photos.

### Audit

<badge color="success">CD-11 · Catégories cohérentes</badge>

Les catégories permettent de distinguer les pièces jointes liées à l'état initial du problème, aux travaux et aux autres documents.

<badge color="warning">CD-12 · À vérifier</badge>

Le modèle doit permettre de déterminer clairement à quel objet appartient chaque pièce jointe:

- Signalement ?
- Intervention ?
- Les deux selon le contexte ?

Il faut également vérifier que les photos avant intervention sont bien possibles dans l'UI Agent, car UC41 couvre explicitement les photos après intervention, pas celles d'avant.

**API gaps:** upload, consultation, suppression éventuelle, stockage et récupération des pièces jointes. Ce sont des dépendances techniques à documenter, pas une raison de modifier le Backend maintenant.

---

## 7. Associations et Multiplicities

Voici les relations importantes à vérifier sur la représentation UML:

| Association | Règle attendue |
|---|---|
| Citoyen – Signalement (créateur) | Un Signalement a 0 ou 1 créateur |
| Citoyen – Confirmation | Une Confirmation a un seul Citoyen |
| Signalement – Confirmation | Une Confirmation concerne un seul Signalement |
| Citoyen – Contestation | Une Contestation a un seul auteur |
| Signalement – Contestation | Une Contestation concerne un seul Signalement |
| Signalement – HistoriqueStatut | Un historique appartient à un Signalement |
| Utilisateur – HistoriqueStatut | L'acteur peut être absent pour certains événements système |
| Signalement – Commentaire | Un Commentaire concerne un seul Signalement |
| Utilisateur – Commentaire | Un Commentaire a un seul auteur |
| PieceJointe – Signalement / Intervention | À vérifier selon la relation dessinée |

Il faut faire attention à un détail: une multiplicité correcte ne garantit pas automatiquement une contrainte d'unicité conditionnelle. Par exemple, « une seule Confirmation active par Citoyen et Signalement » nécessite une règle métier supplémentaire.

---

## 8. Bilan du Groupe 2

<box border radius="lg" padding={3} gap={3}>
  <title size="2xl" color="default" tabularNums>6 Classes</title>
  <text color="secondary" size="xs">Signalement et participation citoyenne</text>
  <divider color="subtle"/>
  <row justify="between">
    Classes analysées
    **6 / 6**
  </row>
  <row justify="between">
    Use Cases couverts
    **UC01–UC41 concernés**
  </row>
  <row justify="between">
    Findings enregistrés
    **8**
  </row>
  <badge color="warning">Reviewed – Open Findings</badge>
</box>

**Registre des findings de ce groupe:**

| ID | Sujet | Statut |
|---|---|---|
| CD-05 | Définition de dateModification | À clarifier |
| CD-06 | Retrait d'une Confirmation | À clarifier |
| CD-07 | Association Administrateur–Contestation | À vérifier |
| CD-08 | Historique transactionnel | Cohérent |
| CD-09 | Calcul de durée du statut | À clarifier |
| CD-10 | Modification du Commentaire | Cohérent |
| CD-11 | Catégories de PieceJointe | Cohérent |
| CD-12 | Association PieceJointe–objets métier | À vérifier |

**Décision:** aucune modification du Class Diagram à ce stade. Les points ouverts restent dans le registre, sans transformer chaque question de conception en correction obligatoire.

Prochaine partie: **Organisation et interventions**, avec Service, CompetenceService, Affectation et Intervention. C'est là qu'on vérifiera notamment la règle centrale du projet: un Agent ne peut intervenir que sur les Signalements affectés à son Service. <MemoryCite />

## You

kmlhom lkol 5alnmcho lel design

## ChatGPT

باش نكمّل الـClass Diagram كامل قبل ما ننتقلوا للـDesign. ما عادش نوقف بعد كل مجموعة: نراجع المجموعات المتبقية، الـInterfaces، الـ11 Enumerations، وبعدها نعمل **bilan global** يربط الـ17 Classes بالـ46 Use Cases والـ24 Screen Templates.

نبدأ بـOrganisation et interventions، وبعدها Notifications et géographie. ما زلنا في مرحلة audit فقط، لا تغييرات في الملفات ولا في الـBackend.

## 1. Groupe 3: Organisation et interventions

المجموعة فيها أربع Classes: `Service`, `CompetenceService`, `Affectation`, `Intervention`.

### A. Service

**Attributes:**
- id: int
- nom: String
- description: String
- email: String `[0..1]`
- telephone: String `[0..1]`
- actif: boolean

**Methods:**
- modifierInformations(...)
- activerService()
- desactiverService()

**Use Cases:** UC27, UC28, UC29, UC30, UC31، وUC34–UC42 حسب الخدمة والـinterventions.

**UI:** Services Management، Service Reports، Interventions، Service Statistics.

**Audit:**
- `actif` يسمح بتعطيل Service دون حذفها.
- `email` و`telephone` معلومات اتصال منطقية.
- `desactiverService()` يلزمها قاعدة واضحة: شنوّة يصير للـAffectations والـInterventions المفتوحة عند تعطيل Service؟

<badge color="warning">CD-13 · À clarifier</badge>

تعطيل Service لا يجب أن يترك Signalements affectés أو Interventions نشطة في وضع غير محدد.

### B. CompetenceService

**Attributes:**
- id: int
- typeProbleme: TypeProbleme
- description: String `[0..1]`

**Methods:**
- modifierDescription(description)
- estCompatible(type): boolean

**Use Cases:** UC27 وUC30.

**UI:** Services Management → Competencies Tab، وAssignments Management عند اختيار Service compétent.

**Audit:**

- ربط compétence بنوع المشكلة منطقي.
- `estCompatible()` يخدم التحقق من توافق Service مع TypeProbleme.
- يلزم تحديد هل Service يمكنها امتلاك عدة Compétences من نفس النوع أو واحدة فقط.

<badge color="warning">CD-14 · Contrainte à préciser</badge>

لازم تحديد Unicité `(Service, TypeProbleme)` حتى ما يتسجلوش نفس الاختصاص مرتين لنفس Service.

### C. Affectation

**Attributes:**
- id: int
- dateAffectation: LocalDateTime
- dateFin: LocalDateTime `[0..1]`
- commentaire: String `[0..1]`

**Methods:**
- modifierCommentaire(commentaire)
- cloturerAffectation(date)
- estActive()

**Use Cases:** UC27، UC35، UC34–UC42، وخاصة نقل Signalement بين الخدمات.

**UI:** Assignments Management، Assignment History، Report Details، Service Reports.

**قواعد métier:**
- Affectation واحدة active كحد أقصى لكل Signalement.
- Transfert = إغلاق Affectation القديمة ثم إنشاء Affectation جديدة.
- Agent المسؤول عن Intervention يجب أن ينتمي إلى Service متاع Affectation عند إنشائها.

<badge color="success">CD-15 · Règles cohérentes</badge>

**نقطة مهمة:** الـAffectation هي سجل تاريخي، موش مجرد حقل `serviceId` داخل Signalement. وهذا يسمح بتتبع التحويلات بين الخدمات.

<badge color="warning">CD-16 · À vérifier</badge>

يلزم التأكد أن الـMultiplicity تسمح بأكثر من Affectation تاريخية لنفس Signalement، مع تطبيق شرط واحدة active فقط كقاعدة métier.

### D. Intervention

**Attributes:**
- id: int
- dateProgrammation: LocalDateTime
- dateDebut: LocalDateTime `[0..1]`
- dateFin: LocalDateTime `[0..1]`
- dureeEstimee: int
- nomEquipe: String
- statut: StatutIntervention
- descriptionTravaux: String
- observation: String `[0..1]`

**Methods:**
- demarrerIntervention()
- terminerIntervention()
- modifierProgrammation(date)
- calculerDureeReelle()

**Use Cases:** UC35–UC41.

**UI:** Interventions List/Calendar، Intervention Details.

**Audit:**
- `dateDebut` و`dateFin` يدعمو تسجيل بداية ونهاية التدخل.
- `descriptionTravaux` و`observation` يدعمو UC40.
- `statut` يدعم حالات التدخل المختلفة.
- `dureeEstimee` و`calculerDureeReelle()` عندهم أدوار مختلفة ومتكاملة.

<badge color="warning">CD-17 · À clarifier</badge>

`terminerIntervention()` لازم ما يبدّلش Signalement إلى `RESOLU`. هذا منصوص عليه صراحة في Business Constraints.

<badge color="warning">CD-18 · À clarifier</badge>

يلزم تحديد هل `nomEquipe` اسم حر للفريق أو مرجع لفريق موجود في النظام. حالياً ما عندناش Class `Equipe` في الـ17 Classes.

**ملاحظة:** الصور قبل وبعد التدخل مرتبطة بـPieceJointe، لكن يلزم التأكد من العلاقة الدقيقة بين PieceJointe وIntervention.

---

## 2. Groupe 4: Notifications et géographie

### A. Notification

**Attributes:**
- id: int
- titre: String
- contenu: String
- dateCreation: LocalDateTime
- dateEnvoi: LocalDateTime `[0..1]`
- dateLecture: LocalDateTime `[0..1]`
- type: TypeNotification
- canal: CanalNotification
- statutEnvoi: StatutEnvoi

**Methods:**
- marquerCommeLue()
- estLue()
- estEnvoyee()

**Use Cases:** UC21، UC43، UC44، UC45.

**UI:** Notifications Center، Profile → Notification Preferences.

**Business Constraints:**
- كل Notification عندها destinataire واحد بالضبط.
- الربط مع Signalement وIntervention اختياري.
- Email وSMS قنوات خارجية مشروطة بتفعيلها وقبولها.

<badge color="success">CD-19 · Structure cohérente</badge>

**CD-20 · À clarifier**

`statutEnvoi` عنده القيم:
- EN_ATTENTE
- ENVOYEE
- ECHEC

لكن `dateLecture` تخص قراءة الإشعار داخل التطبيق. يلزم تحديد كيف يتم تمثيل القراءة دون خلطها بحالة إرسال Email أو SMS.

**CD-21 · À vérifier**

لازم نتأكد من أن Association `destinataire` تضمن مستخدماً واحداً لكل Notification، وأن Notification ما تتبعثش لقائمة مستخدمين داخل نفس السجل.

### B. ZoneGeographique

**Attributes:**
- id: int
- nom: String
- typeZone: TypeZone
- codePostal: String `[0..1]`
- description: String `[0..1]`

**Methods:**
- modifierInformations(...)
- estSousZoneDe(zone)
- obtenirZoneParente()

**Use Cases:** UC01، UC05، UC31، UC46.

**UI:** Public Map، Create Report Wizard، Geographic Zones Management.

**Associations:**
- ZoneGeographique عندها parent اختياري.
- ZoneGeographique تنجم تحتوي عدة sous-zones.
- Service عندها عدة Zones de couverture، والـZone تنجم تكون مغطاة من أكثر من Service.
- كل Signalement ينتمي إلى ZoneGeographique واحدة بالضبط.

<badge color="warning">CD-22 · UML Gap</badge>

**Geographic Geometry غير موجودة في Class Diagram.**

عنا `nom`, `typeZone`, `codePostal`, `description`، لكن ما عناش attribute يمثّل الحدود الجغرافية للمنطقة.

هذا نقص مهم بالنسبة لـ:
- تحديد إذا Signalement داخل Zone.
- عرض حدود Zone على الخريطة.
- إدارة Geographic Coverage.
- التحقق من نطاق تدخل Service.

ما نقرروش توا نوع الـGeometry أو طريقة التخزين. نسجلوها كـgap تصميمي.

## 3. Interfaces et Enumerations

هاذم ماهمش Business Classes إضافية، لكنهم جزء من الـClass Diagram ولازم نراجعوهم زادة.

### A. Interface Validable

الـInterface الظاهرة بوضوح في الرسم:

- `peutEtreValide(): boolean`
- `valider(): void`
- `rejeter(): void`

**الارتباط métier:** التحقق الإداري من صلاحية Signalement.

**Use Cases:** UC23 Valider un signalement، UC25 Rejeter un signalement.

**Audit:**

<badge color="success">CD-23 · Cohérent</badge>

وجود Interface يسمح بتحديد عقد مشترك للعمليات المرتبطة بالتحقق والرفض.

لكن يلزم التأكد أن `valider()` و`rejeter()` ما يكرروش منطق تغيير الحالة الموجود في `Signalement` بطريقة تسبب تضارباً. الـInterface تحدد السلوك، والـClass المنفذة مسؤولة عن تطبيقه.

### B. Deuxième Interface

الـCahier يذكر وجود Interface ثانية ضمن إجمالي 2 Interfaces، لكن النص المستخرج من الرسم ما يسمحليش نثبت اسمها ومحتواها بثقة.

<badge color="warning">CD-24 · Source à vérifier</badge>

ما باش نخترعش اسم Interface لمجرد إكمال العدد. يلزم الرجوع إلى المصدر UML الأصلي أو نسخة أوضح من الرسم قبل اعتمادها.

### C. Les 11 Enumerations

| Enumeration | Valeurs |
|---|---|
| `StatutSignalement` | EN_ATTENTE_VALIDATION, VALIDE, AFFECTE_AU_SERVICE_COMPETENT, INTERVENTION_PROGRAMMEE, EN_COURS_INTERVENTION, RESOLU, REJETE, DOUBLON |
| `TypeProbleme` | NID_DE_POULE, FISSURE_CHAUSSEE, DEGRADATION_CHAUSSEE, TROTTOIR_ENDOMMAGE, OCCUPATION_ILLICITE_TROTTOIR, STATIONNEMENT_OBSTRUCTIF |
| `Priorite` | FAIBLE, MOYENNE, ELEVEE, CRITIQUE |
| `TypeNotification` | VALIDATION, REJET, AFFECTATION, PROGRAMMATION, CHANGEMENT_STATUT, RESOLUTION, RAPPEL, PROXIMITE, DOUBLON, CONTESTATION |
| `CanalNotification` | APPLICATION, EMAIL, SMS |
| `TypeZone` | GOUVERNORAT, DELEGATION, MUNICIPALITE, QUARTIER |
| `TypeFichier` | IMAGE, DOCUMENT |
| `CategoriePieceJointe` | AVANT_INTERVENTION, APRES_INTERVENTION, AUTRE |
| `StatutEnvoi` | EN_ATTENTE, ENVOYEE, ECHEC |
| `StatutContestation` | EN_ATTENTE, ACCEPTEE, REJETEE |
| `StatutIntervention` | PLANIFIEE, EN_COURS, TERMINEE, ANNULEE, REPORTEE |

**Audit des Enumerations:**

- `StatutSignalement`: couvre le cycle administratif et opérationnel, mais il faut vérifier les transitions autorisées entre les états.
- `Priorite`: cohérente avec UC24.
- `TypeProbleme`: cohérent avec les catégories proposées aux citoyens et les compétences des services.
- `TypeNotification` et `CanalNotification`: cohérents avec UC43–UC45.
- `TypeZone`: cohérent avec la hiérarchie géographique.
- `CategoriePieceJointe`: couvre les photos avant et après intervention.
- `StatutEnvoi`: cohérent pour le suivi technique d'envoi.
- `StatutContestation`: couvre les décisions possibles.
- `StatutIntervention`: couvre les états principaux, mais les transitions doivent être formalisées.

<badge color="warning">CD-25 · À formaliser</badge>

Les Enumerations définissent les valeurs possibles, mais ne définissent pas les transitions autorisées. Par exemple, il faut empêcher qu'une Intervention `TERMINEE` repasse directement à `EN_COURS` si le métier ne le permet pas.

## 4. Bilan global des 17 Business Classes

توا نربطو الـ17 Classes بالمجموعات والوظائف الرئيسية.

| Groupe | Classes | Couverture principale |
|---|---|---|
| Identité | Utilisateur, Citoyen, Employe, Agent, Administrateur | UC11–UC14, UC21–UC42 |
| Signalements | Signalement | UC01–UC10, UC15–UC20, UC22–UC41 |
| Participation | Confirmation, Contestation, Commentaire | UC17–UC20, UC32 |
| Traçabilité | HistoriqueStatut | UC23–UC27, UC34–UC41 |
| Documents | PieceJointe | UC07, UC20, UC41 |
| Organisation | Service, CompetenceService | UC27–UC31, UC34–UC42 |
| Affectation | Affectation | UC27, UC35–UC41 |
| Opérations | Intervention | UC35–UC41 |
| Notifications | Notification | UC21, UC43–UC45 |
| Géographie | ZoneGeographique | UC01, UC05, UC31, UC46 |

<box border radius="lg" padding={3} gap={3}>
  **Réconciliation du modèle**
  <grid columns={2} gap={3}>
    <grid-item>
      <title size="2xl" color="default" tabularNums>17</title>
      <text color="secondary" size="xs">Business Classes</text>
    </grid-item>
    <grid-item>
      <title size="2xl" color="default" tabularNums>2</title>
      <text color="secondary" size="xs">Interfaces</text>
    </grid-item>
    <grid-item>
      <title size="2xl" color="default" tabularNums>11</title>
      <text color="secondary" size="xs">Enumerations</text>
    </grid-item>
    <grid-item>
      <title size="2xl" color="default" tabularNums>46</title>
      <text color="secondary" size="xs">Use Cases</text>
    </grid-item>
  </grid>
  <divider color="subtle"/>
  <row justify="between">
    Screen Templates
    **24**
  </row>
  <row justify="between">
    Findings enregistrés
    **25**
  </row>
  <badge color="warning">Audit structurel terminé, vérification source restante</badge>
</box>

## 5. Registre global des findings

Voici la consolidation des points identifiés. Les éléments marqués « Cohérent » ne sont pas des corrections à effectuer.

| ID | Sujet | État |
|---|---|---|
| CD-01 | Redondance `accepteCanal()` | À clarifier |
| CD-02 | Multiplicité Agent–Service | À vérifier |
| CD-03 | Unicité Administrateur | À vérifier |
| CD-04 | Responsabilités Employe | À clarifier |
| CD-05 | `dateModification` Signalement | À clarifier |
| CD-06 | Désactivation Confirmation | À clarifier |
| CD-07 | Association Admin–Contestation | À vérifier |
| CD-08 | Historique transactionnel | Cohérent |
| CD-09 | Calcul durée statut | À clarifier |
| CD-10 | Modification Commentaire | Cohérent |
| CD-11 | Catégories PieceJointe | Cohérent |
| CD-12 | Associations PieceJointe | À vérifier |
| CD-13 | Désactivation Service | À clarifier |
| CD-14 | Unicité des compétences | À préciser |
| CD-15 | Transfert Affectation | Cohérent |
| CD-16 | Affectations historiques | À vérifier |
| CD-17 | Fin Intervention ≠ résolution | À clarifier |
| CD-18 | Représentation Equipe | À clarifier |
| CD-19 | Structure Notification | Cohérent |
| CD-20 | Statut envoi / lecture | À clarifier |
| CD-21 | Destinataire Notification | À vérifier |
| CD-22 | Geographic Geometry | Gap UML |
| CD-23 | Interface Validable | Cohérent |
| CD-24 | Nom de la deuxième Interface | Source à vérifier |
| CD-25 | Transitions des Enumerations | À formaliser |

## 6. Classes et Screens: ce qu'il faut retenir pour le Design

الـClass Diagram ما يفرضش علينا 17 Screens إضافية. بالعكس، الـ24 Screen Templates الموجودة في Master UI Specification تستعمل نفس الـDomain Model.

أمثلة مهمة:

- Report Details يستعمل Signalement, Commentaire, Confirmation, Contestation, HistoriqueStatut وPieceJointe.
- Assignments Management يستعمل Affectation, Service, Agent وCompetenceService.
- Intervention Details يستعمل Intervention, Affectation, Agent وPieceJointe.
- Notifications Center يستعمل Notification وUtilisateur.
- Geographic Zones Management يستعمل ZoneGeographique وService.

يعني في مرحلة الـDesign، لازم كل Screen يعرض العمليات والبيانات المناسبة للـClasses، دون إضافة وظائف أو بيانات غير مدعومة بالمتطلبات.

## 7. API Gaps: ما يلزمش نخلطوها مع UML

هذه أهم الوظائف التي تحتاج دعم Backend أو Integration، حسب التغطية التي راجعناها:

| Domain | API / Integration gaps |
|---|---|
| Signalement | CRUD, filtering, status history, anonymous tracking |
| Participation | Confirmations, contestations, comments |
| Documents | Upload/download attachments |
| Organisation | Services, competencies, agents |
| Affectation | Create, transfer, close, history |
| Intervention | Schedule, start, postpone, cancel, finish, photos |
| Notification | List, read/unread, delivery status, email/SMS |
| Géographie | Geographic boundaries, map data, coverage |
| Statistics | Aggregations and global/service statistics |

هاذم يتسجلو كـAPI gaps. ما نبدلوش Models ولا Services ولا Controllers لمجرد أن الـUI يحتاجهم.

---

## 8. Décision finale avant le Design

<box border radius="lg" padding={3} gap={2}>
  <title size="lg">CiviTrack · UML Coverage Audit</title>
  <badge color="success">First-pass review completed</badge>
  - [x] Use Case Diagram: UC01–UC46.
  - [x] Class Diagram: 17 Business Classes.
  - [x] Interfaces and Enumerations reviewed.
  - [x] Main business constraints reviewed.
  - [x] Class-to-Use Case mapping.
  - [x] Class-to-Screen mapping.
  - [x] API gaps documented.
  - [ ] Verify the second Interface against the original UML source.
  - [ ] Resolve findings that affect the final UI requirements.
</box>

**الخلاصة:** نجموا ننتقلوا إلى مرحلة Design بعد تثبيت نقطة المصدر الخاصة بالـInterface الثانية وتحديد الـFindings اللي عندها تأثير مباشر على الشاشات.

الـDesign غادي يكون مبني على:
1. الـ24 Screen Templates، موش عدد جديد.
2. الـUse Case Diagram والـClass Diagram بعد تثبيت النقاط المفتوحة.
3. Master UI Specification وDesign System المعتمدين.
4. الـAPI gaps تبقى موثقة، دون اختراع Backend functionality.

**ما تبدّل حتى ملف أو UML أو Backend.** الـClass Diagram audit تسكّر في المراجعة الأولية، والانتقال القادم هو Design Audit ثم مواصلة تصميم الشاشات screen-by-screen، مع المحافظة على الموافقات السابقة. <MemoryCite />

## You

abda

## ChatGPT

نرجع للـDesign حسب آخر checkpoint، موش نعاودوا نبدأوا من الصفر.

الشاشة الحالية هي **Connexion / Login** جديدة داخل نفس CiviTrack Stitch project. الـConnexion Remix القديمة محذوفة وما نستعملوهاش كمرجع. نعتمدوا الـMaster UI Specification والـDesign System الرسمي والهوية البصرية للشاشات Public المعتمدة.

آخر مرحلة وصلنالها هي **Code Review**: نثبتوا ملف `Interface/civitrack_connexion.html` في branch `interface/html`، وبعدها نراجعوا الكود قبل ما نعتمدوا الشاشة. 

## 1. Connexion: Code Review

<row align="center" gap={2}>
  <badge color="success">File found</badge>
  <badge color="warning">Not approved</badge>
</row>

<text color="secondary" size="xs">Branch: `interface/html` · File: `Interface/civitrack_connexion.html`</text>

تم العثور على الملف وقراءة محتواه من GitHub.

- Commit SHA: `e50110d4eed405231ff5de17f6f56239279f1e33`
- <Link url="https://github.com/Amuuuuuuuu/OOP-Project/blob/interface/html/Interface/civitrack_connexion.html" title="Open current Connexion HTML"/>

### 2. مقارنة الشاشة بالـMaster UI Specification

| Requirement | HTML actuel | Résultat |
|---|---|---|
| Email + Password | موجودين | <badge color="success">OK</badge> |
| Show / Hide Password | موجود | <badge color="success">OK</badge> |
| Forgot Password | رسالة تقول غير متاح | <badge color="warning">Incomplete</badge> |
| Invalid Credentials | State موجود | <badge color="success">OK</badge> |
| Inactive Account | State موجود | <badge color="success">OK</badge> |
| Network Error | State موجود | <badge color="success">OK</badge> |
| Loading | Spinner + disabled button | <badge color="success">OK</badge> |
| Role-based Redirect | شرح prototype فقط | <badge color="warning">Incomplete</badge> |
| Existing Login API | غير مربوط | <badge color="warning">Integration pending</badge> |

الـMaster UI Specification يؤكد أن Login API موجود بالفعل، وأن Connexion مخصصة للـVisitor وCitizen وAgent وAdmin، مع redirection حسب الدور. <FileCite ref_id="turn36file1" />

## 3. Code findings

بعد مراجعة HTML وJavaScript، هذه أهم النقاط:

| ID | Finding | Priority |
|---|---|---|
| LOGIN-01 | Form submit يستعمل `setTimeout` ويعرض API gap بدل استدعاء Login API الموجود | High |
| LOGIN-02 | Forgot Password لا ينفذ Action، يعرض فقط رسالة عدم التوفر | Medium |
| LOGIN-03 | Role redirection غير منفذ | High |
| LOGIN-04 | Prototype state controls ظاهرة للمستخدم فوق Login Card | Medium |
| LOGIN-05 | Navigation links تستعمل prototype toast بدل التنقل الحقيقي | Medium |
| LOGIN-06 | يلزم التأكد من منع double submission ومعالجة الأخطاء الحقيقية | Medium |

**نقطة مهمة:** LOGIN-01 وLOGIN-03 موش Backend gaps. الـLogin API موجود. المشكلة هي عدم ربط واجهة HTML بالخدمة الموجودة. ما نبدلوش Backend.

### 4. نقاط جيدة في الكود

- استعمال الـDesign Tokens الرسمية.
- الحفاظ على Logo CiviTrack الموجود.
- استخدام Public Header.
- Form labels و`aria-describedby`.
- حالات `aria-invalid` و`role="alert"`.
- Keyboard focus styles.
- Reduced-motion support.
- Mobile navigation فيها focus trap وEscape handling.
- Responsive classes وtouch targets بحد أدنى 44px.

هذه نقاط صحيحة من مراجعة الكود، لكن ما تعنيش أن العرض البصري تم التحقق منه.

## 5. Prompt de correction

يلزم تصحيح الشاشة في نفس Stitch project، دون Remix للشاشة القديمة ودون تغيير الهوية البصرية.

<WritingBlock id="63182" variant="document"># CiviTrack – Connexion Screen Correction

Refine the existing **Connexion / Login screen** in the current CiviTrack Stitch project.

This is a targeted correction of the existing screen, NOT a redesign and NOT a new project.

## 1. Mandatory references

- Use the official CiviTrack Design System.
- Preserve the existing CiviTrack logo.
- Preserve the visual identity of the approved Public Map and Anonymous Tracking screens.
- Keep the light theme and French UI.
- Preserve the Public Header and its navigation structure.
- Do not use the deleted Connexion Remix as a reference.
- Do not introduce new colors, typography, spacing tokens, or component styles.

## 2. Remove prototype-only controls from the normal screen

The visible "Aperçu prototype" state selector must not appear as a normal user-facing component.

Keep the login screen clean and production-oriented.

If state previews are necessary for design review, keep them separate from the normal user-facing layout and ensure they cannot be mistaken for application functionality.

Do not display developer-oriented controls to ordinary users.

## 3. Forgot Password

The Master UI Specification explicitly includes a Forgot Password action.

Replace the current informational-only interaction with a clearly defined recovery entry point.

- Keep the action visually secondary.
- Provide a dedicated recovery dialog or inline recovery state.
- Include an email field and clear validation.
- Include loading, success, and error states.
- Do not invent a working recovery API or claim that an email was sent.
- If the backend recovery capability is unavailable, clearly identify it as an integration/API gap.

Do not create an additional independent screen template.

## 4. Authentication and role redirection

The existing backend Login API must remain the authentication source.

Do not simulate successful authentication with a timer or fake success state.

The UI must support these outcomes:

- Invalid credentials.
- Inactive account.
- Network/server error.
- Successful authentication.
- Role-based navigation.

After successful authentication, the role returned by the backend determines the destination:

- Citoyen → Citizen Dashboard.
- Agent → Agent Dashboard.
- Administrateur → Admin Dashboard.

Do not infer the role from the email address or from user input.

Do not expose passwords, tokens, or sensitive authentication data in the interface.

Do not modify backend Models, Services, Controllers, or database structures.

If the Stitch prototype cannot implement the actual backend connection, keep the integration clearly identified as pending rather than presenting a fake authentication result.

## 5. Form behavior

Preserve and refine:

- Email validation.
- Required password validation.
- Show/hide password.
- Disabled submit button during loading.
- Loading spinner and accessible status.
- Clear error messages.
- Focus management after validation errors.
- Prevention of duplicate submissions.

Errors must not cause unexpected layout shifts.

## 6. Navigation

Preserve the existing Public Header.

The links must have their intended destinations:

- Carte publique.
- Créer un signalement.
- Suivre un signalement.
- Connexion.
- Inscription.

Do not present a toast as if it were real navigation.

For destinations not implemented in the current prototype, clearly preserve their destination intent without inventing completed workflows.

Keep the mobile navigation accessible, keyboard-operable, and consistent with the Public navigation.

## 7. Responsive requirements

Preserve the established six viewport targets:

1. Desktop: 1440×900.
2. Compact desktop: 1024×768.
3. Tablet: 900×800.
4. Narrow tablet: 768×900.
5. Mobile: 390×844.
6. Small mobile: 360×800.

Ensure that:

- The login card remains readable and centered.
- No horizontal overflow occurs.
- Inputs and buttons remain usable.
- Error messages and recovery states fit on mobile.
- The mobile drawer does not cover or trap the page after closing.

## 8. Accessibility

Maintain:

- Semantic HTML.
- Explicit form labels.
- Accessible error announcements.
- Visible keyboard focus.
- Correct button types.
- Keyboard-operable password visibility control.
- Reduced-motion support.
- Minimum 44×44px touch targets on mobile.

## 9. Strict exclusions

Do not:

- Change the CiviTrack logo.
- Change the official Design System.
- Create another Stitch project.
- Reuse the deleted Connexion Remix.
- Modify other screens.
- Modify backend code or database structures.
- Invent a password recovery API.
- Claim successful authentication without a real backend response.

## Expected result

A refined, responsive, accessible Connexion screen consistent with the approved CiviTrack Public screens and the Master UI Specification.

Keep the existing screen structure wherever possible. Make only the corrections required above.</WritingBlock>

## 6. Approval status

<box border radius="lg" padding={3} gap={2}>
  <row justify="between">
    **Connexion**
    <badge color="warning">Under Review</badge>
  </row>
  <divider color="subtle"/>
  - [x] Latest HTML fetched.
  - [x] Structural code review.
  - [x] Design tokens checked.
  - [ ] Apply targeted corrections in Stitch.
  - [ ] Add corrected HTML to `interface/html`.
  - [ ] Fetch and review corrected HTML.
  - [ ] Validate six viewports manually.
  - [ ] Final approval.
</box>

الخطوة الحالية: طبّق الـcorrection prompt في نفس Stitch project. بعد ما تضيف HTML المصحّح إلى branch، نعاودوا نعملوا Fetch للنسخة الجديدة ونراجعوا التعديلات. ما نعتبروش Connexion Approved قبل مراجعة الكود والتحقق البصري متاعك في الـ6 viewports. <MemoryCite />

---

If you want, I can:

- اكمل مراجعة وتصحيح شاشة Connexion
- ابدأ تصميم الشاشة التالية في Master UI
- راجع نقاط الAPI gap الموثقة لدعم الواجهة