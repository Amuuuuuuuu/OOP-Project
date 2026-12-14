# Branch · Branch · Branch · Analyse du projet ECOCITY (19) (1) (45) (13)

## ChatGPT

El problème principal fi **Report Details – Citizen**. J'ai trouvé **5 écarts** :

### 1. Confirmation du problème : mauvais sens
<badge color="danger">Important</badge>

- Le Cahier de conception prévoit que le citoyen confirme que **le problème est toujours présent**.
- L'interface affiche « Confirmer la résolution ».

Ce sont deux actions opposées. Il faut corriger le sens de l'action et son libellé.

### 2. Retirer une confirmation
<badge color="danger">Manquant</badge>

Le Cahier prévoit que le citoyen puisse retirer sa confirmation. L'interface ne propose pas cette action.

### 3. Ajouter de nouvelles photos
<badge color="danger">Manquant</badge>

UC20 prévoit l'ajout de photos actualisées par le citoyen. L'interface affiche les anciennes photos, mais ne permet pas d'en ajouter.

### 4. Ajouter une pièce jointe à une contestation
<badge color="warning">Incomplet</badge>

Le formulaire de contestation mentionne une pièce jointe optionnelle, mais ne permet pas réellement de sélectionner un fichier.

### 5. Fonctionnalités non connectées au backend
<badge color="info">API gap</badge>

Les commentaires, confirmations, contestations et photos fonctionnent uniquement en simulation. Aucune opération réelle n'est enregistrée dans la base de données.

---

### Résumé

| Problème | Nature |
|---|---|
| Mauvais sens de confirmation | Erreur fonctionnelle |
| Retrait de confirmation absent | Fonction manquante |
| Ajout de photos absent | Fonction manquante |
| Pièce jointe de contestation inactive | Fonction incomplète |
| Absence de connexion API | Limitation backend |

**Il y a aussi une incohérence documentaire :** le retrait de confirmation figure dans le Cahier de conception, mais n'est pas clairement représenté comme Use Case distinct.

Ce sont les écarts identifiés à ce stade, pas encore une liste définitive de toutes les anomalies de CiviTrack.

## You

btounsi

## ChatGPT

El mochkla fi écran **Détails du signalement (Citizen)**. L9it 5 écarts:

### 1. Confirmation du problème
<badge color="danger">Erreur fonctionnelle</badge>

- Le Cahier de conception يقول elli citoyen يأكّد elli **el mochkel mazél mawjoud**.
- Ama fel interface fama bouton « Confirmer la résolution ».

المعنى متاعهم بالعكس. يلزم نصلّحو الـaction والـlibellé.

### 2. Retirer une confirmation
<badge color="danger">Manquant</badge>

الـCahier يسمح للـcitoyen elli سبق أكّد، ينجم يتراجع ويسحب confirmation متاعو. الـinterface ما فيهاش هالـaction.

### 3. Ajouter des photos
<badge color="danger">Manquant</badge>

UC20 ينصّ elli citoyen ينجم يزيد photos jdod باش يوضّح حالة المشكل. الـinterface تعرض الصور الموجودة، أما ما تسمحش بإضافة صور جديدة.

### 4. Pièce jointe fi contestation
<badge color="warning">Incomplet</badge>

Formulaire mta3 contestation يذكر pièce jointe optionnelle، أما ما فماش إمكانية حقيقية باش تختار fichier وتضيفو.

### 5. Connexion Backend
<badge color="info">API gap</badge>

Les fonctionnalités hedhouma مازالوا simulation seulement:
- Commentaires
- Confirmations
- Contestations
- Ajout des photos

يعني الـactions تظهر وتخدم في الـprototype، أما ما تسجّل حتى شيء فعلي في قاعدة البيانات.

---

### Résumé

| Écart | Type |
|---|---|
| Mauvais sens de confirmation | Erreur fonctionnelle |
| Retrait de confirmation absent | Fonction manquante |
| Ajout de photos absent | Fonction manquante |
| Pièce jointe inactive | Fonction incomplète |
| Backend non connecté | API gap |

**Zeda fama incohérence fel documentation:** retrait de confirmation موجود في Cahier de conception، أما موش واضح كـUse Case مستقل في diagramme.

هاذم المشاكل اللي اكتشفناهم في المرحلة هاذي. مازلنا ما كمّلناش audit متاع بقية الـécrans، وما عملنا حتى modification في الكود.

## You

aya nsal7o

## ChatGPT

Bch nsal7ouhom, نبداو بـ **Report Details – Citizen** فقط. ما نبدلوش الـDesign System وما نمسّوش الـBackend. نعطيك Prompt موجّه لـStitch يصلّح الـ4 نقاط الوظيفية، ويخلّي الـAPI gaps واضحة.

راجعت من جديد الـCahier de conception، بالذات §2.1.6. هاذي هي المتطلبات المعتمدة.

<WritingBlock id="58326" variant="document"># CiviTrack – Corrective Update: Report Details (Citizen View)

Work on the **existing Citizen Report Details screen** in the existing CiviTrack Stitch project.

This is a targeted functional correction, NOT a redesign.

## 1. Preserve the existing screen

- Keep the current CiviTrack visual identity and Design System.
- Preserve the existing layout, navigation, typography, colors, spacing, cards, buttons, status badges and responsive behavior.
- Do not recreate the screen from scratch.
- Do not modify other screens.
- Do not create a new screen or a new design system.
- Keep the existing report information, attachments, questionnaire, status history and comments sections.

## 2. Correct the citizen confirmation action

The current action "Confirmer la résolution" is incorrect.

Replace it with:

**"Confirmer que le problème est toujours présent"**

The confirmation means that the citizen reports that the problem has NOT actually disappeared.

Requirements:
- Update the action label, dialog title, description and confirmation message.
- Make the meaning unambiguous.
- Never describe this action as confirming that the problem is resolved.
- Allow only one active confirmation per citizen per report.
- If the citizen has already confirmed, replace the confirmation action with **"Retirer ma confirmation"**.
- Add a confirmation dialog before withdrawal.
- Make the interface distinguish between an active confirmation and a withdrawn confirmation.
- Preserve the conceptual confirmation history, including withdrawn confirmations.
- Do not invent a new report status or automatically change the report status.

## 3. Add the missing photo update action

Add a clearly visible action:

**"Ajouter des photos actualisées"**

Requirements:
- Allow the citizen to select new photos.
- Display selected photos as previews before confirmation.
- Allow the citizen to remove a selected photo before submitting.
- Validate supported image formats and file size.
- Show clear validation errors.
- Add a confirmation step before submitting.
- Clearly distinguish existing report attachments from newly selected photos.
- Do not replace or delete existing attachments.
- Do not invent a maximum number of photos if it is not specified by the project requirements.

Because the current backend does not expose this functionality, the prototype must only simulate the selection and preview. It must clearly explain that the actual upload is not connected.

## 4. Correct the contestation attachment area

The current contestation form mentions an optional attachment but does not provide a real file-selection control.

Add a functional prototype file selector with:
- Clear label: "Ajouter une pièce justificative (facultatif)".
- File selection.
- Selected filename and removal action.
- Basic file validation.
- Clear prototype/API limitation notice.

Do not claim that the attachment has been uploaded or saved.

Keep the contestation available only when the report status is `RESOLU`.

Preserve the existing reason and explanation validation.

Do not allow multiple pending contestations for the same citizen and report in the prototype state.

## 5. Prototype behavior and API limitations

This project is currently a UI prototype.

- Do not invent API endpoints.
- Do not add backend code.
- Do not simulate a successful database save.
- Do not claim that confirmations, withdrawals, photos, comments or contestations are permanently stored.
- Use clearly labelled local demo states only.
- Display an honest notice when an action cannot be persisted because the API is unavailable.
- Never display a fake success message suggesting a real operation was completed.

## 6. Accessibility and responsive behavior

Preserve and verify:
- Semantic HTML.
- Accessible labels and descriptions.
- Keyboard navigation.
- Modal focus trap.
- Escape handling.
- Focus restoration after closing dialogs.
- Correct `aria-expanded`, `aria-invalid` and dialog attributes.
- Visible focus indicators.
- Mobile touch targets.
- Reduced-motion support.

Do not regress the existing modal accessibility implementation.

## 7. Strict exclusions

Do not:
- Modify the backend, Java models, services, controllers or database.
- Change other screens.
- Change the CiviTrack logo.
- Invent new business rules.
- Change the existing report lifecycle.
- Add unsupported citizen permissions.
- Redesign the entire page.

## 8. Final verification

Before considering the correction complete, verify:
1. The confirmation action has the correct meaning.
2. The citizen can switch between active confirmation and withdrawal states.
3. Photo selection, preview and removal work in the prototype.
4. Contestation attachment selection and removal work.
5. Contestation remains restricted to `RESOLU`.
6. No fake backend persistence is claimed.
7. Existing functionality and accessibility are preserved.
8. All six required viewports remain supported.

Keep the result within the existing CiviTrack project and update the existing Citizen Report Details design only.</WritingBlock>

**Tawa:** ابعث الـPrompt لـStitch في نفس المشروع، وكي تكمل وتضيف الـHTML للـbranch `interface/html`، قولي **"zidtha"**.

بعدها نجيب النسخة الجديدة من GitHub ونراجع الكود والتفاعلات قبل ما نعتبرو الإصلاح صحيح. وبعدها إنت تعمل validation بصري للـ6 viewports. ما نستعجلوش في الـApproved.

## You

ani zedto

## ChatGPT

Fetched latest version mel GitHub. El fichier تبدّل فعلاً، والـ4 corrections الأساسية موجودين:

- تصحيح confirmation باش تولّي «Confirmer que le problème est toujours présent».
- إضافة إمكانية سحب confirmation مع historique prototype.
- إضافة sélection وpreview وsuppression متاع الصور.
- إضافة sélection وsuppression متاع pièce jointe في contestation.

<badge color="success">4 corrections présentes</badge>

أما مراجعة الكود لقات زوز مشاكل يلزمنا نصلحوهم قبل ما نعتبرو التعديل ناجح.

### المشاكل اللي مازالت

1. **Pièce jointe تتنقل بين signalements في prototype:** المتغيّر `pendingContestAttachment` global. إذا تختار fichier في signalement وبعد تبدّل للـsignalement التجريبي الآخر، الملف ينجم يبقى مربوط بالـcontestation الجديدة. لازم يتفسخ عند تبديل dossier أو يتخزّن حسب dossier.

2. **Limite 5 Mo موش مثبتة في متطلبات المشروع:** الكود فرض 5 Mo لكل photo وpièce jointe. ما عناش requirement موثّق يفرض الحجم هذا. ما يلزمناش نخترعو business rule.

3. **تنظيف الصور المؤقتة:** الـpreview يستعمل `URL.createObjectURL()`، أما تبديل السيناريوهات وإعادة عرض الصور ما يضمنوش تحرير كل الـURLs القديمة. يلزم cleanup لتفادي تراكم الموارد.

### Prompt correction لـStitch

<WritingBlock id="58327" variant="document"># CiviTrack – Targeted Bug Fixes: Citizen Report Details

Correct only the following issues in the existing Citizen Report Details screen.

Do not redesign the page or modify unrelated functionality.

## 1. Prevent contestation attachments from leaking between reports

Currently, `pendingContestAttachment` is a global variable.

When the user switches between prototype report scenarios, a file selected for one report may remain attached to the contestation of another report.

Fix this behavior:
- Clear the pending contestation attachment whenever the active report scenario changes.
- Reset the file input, selected filename display and validation error.
- Ensure that a file selected for one report can never appear in another report's contestation.
- Preserve the existing file-selection, validation and removal behavior.

## 2. Remove the invented 5 MB limit

The project requirements do not define a maximum file size of 5 MB for these actions.

- Remove the arbitrary 5 MB restriction from the citizen photo update and contestation attachment selectors.
- Do not replace it with another invented limit.
- Keep supported file-type validation.
- Keep the existing prototype/API limitation notice.
- Do not invent a maximum number of photos.

## 3. Clean up temporary photo preview URLs

The photo previews use `URL.createObjectURL()`.

Ensure every temporary object URL is revoked when:
- A selected photo is removed.
- The photo selection is cancelled.
- The photo preview is discarded or replaced.
- The user switches away from a scenario and its temporary previews are no longer needed.

Avoid revoking URLs that are still actively used by visible previews.

## Strict constraints

- Do not modify the backend.
- Do not change Models, Services, Controllers or database.
- Do not modify other screens.
- Preserve the corrected confirmation and withdrawal behavior.
- Preserve the contestation restriction to status `RESOLU`.
- Preserve all existing accessibility and responsive behavior.
- Do not change the CiviTrack Design System.

After the fix, verify that switching between prototype reports never carries an attachment across reports, that no arbitrary file-size limit remains, and that temporary preview URLs are properly cleaned up.</WritingBlock>

**Statut actuel:** الإصلاحات الأساسية موجودة، أما الشاشة مازالت Under Review. ابعث هالـcorrection prompt، وبعد ما تزيد النسخة الجديدة للـbranch نعمل fresh fetch ونعاود نراجعها. ما نبدلوش Approved قبل ما نتأكدو.

## You

3mlt update

## ChatGPT

جبت النسخة الجديدة من GitHub وعملت عليها مراجعة ثانية.

<box border radius="lg" padding={3} gap={2}>
  <row align="center" justify="between">
    **Report Details – Citizen**
    <badge color="success">Corrections verified</badge>
  </row>
  <text color="secondary" size="xs">Latest SHA: `11b4183b51f2de09ab907e8b0d424f487ce1475b`</text>
  <divider color="subtle"/>
  <row align="center" gap={2}>
    <icon name="check-circle-filled" color="success" />
    Attachment تتفسخ عند تبديل signalement.
  </row>
  <row align="center" gap={2}>
    <icon name="check-circle-filled" color="success" />
    Limite 5 Mo تحذفت من validation.
  </row>
  <row align="center" gap={2}>
    <icon name="check-circle-filled" color="success" />
    Object URLs تتنظف عند حذف الصور أو إلغاء الاختيار أو تبديل dossier أو مغادرة الصفحة.
  </row>
  <row align="center" gap={2}>
    <icon name="check-circle-filled" color="success" />
    Confirmation وretrait مازالوا بالمعنى الصحيح.
  </row>
  <row align="center" gap={2}>
    <icon name="check-circle-filled" color="success" />
    Photo selection وcontest attachment موجودين.
  </row>
  <row align="center" gap={2}>
    <icon name="check-circle-filled" color="success" />
    ما فماش `fetch()` ولا `XMLHttpRequest` ولا `href="#"`.
  </row>
</box>

### النتيجة

<badge color="success">Code review passed</badge>

الـ3 corrections اللي طلبناهم موجودين في الكود الجديد. ما لقيتش regression واضح في الأجزاء اللي راجعتها.

**باقي عليك validation بصري للـ6 viewports**:
- 1440×900
- 1024×768
- 900×800
- 768×900
- 390×844
- 360×800

وزيد جرّب تبديل signalement بعد اختيار pièce jointe، وحذف photo بعد ظهور الـpreview.

الـscreen تبقى **Under Review** إلى أن تأكدلي اللي الاختبارات هاذم الكل mriglin. مازلنا ما نعلنوش Approved اعتماداً على الكود وحده.

## You

viewpoint mriglin

## ChatGPT

<badge color="success" size="lg">Approved</badge>

تم اعتماد **Report Details – Citizen** من جديد بعد الإصلاحات والـvalidation البصري.

- Code review: Passed.
- Corrections: 3/3 vérifiées.
- Responsive validation: 6/6 mriglin.
- Confirmation وRetrait: validés.
- Ajout des photos وPièce jointe: validés.
- Backend: ما تبدّل فيه حتى شيء، والـAPI gaps مازالوا موثّقين.

**Statut النهائي: Approved.**

نكملوا الـInventory بالـécran التالي: **Inscription**، وما نعاودوش نراجعوا شاشة اعتمدناها إلا إذا يظهر سبب جديد. <MemoryCite />

## You

abda

## ChatGPT

## Audit CiviTrack: Inscription

J'ai récupéré la dernière version depuis GitHub et terminé la revue du code.

<row align="center" gap={2}>
  <badge color="success">Code review passed</badge>
  <badge color="warning">Under Review</badge>
</row>

**Fichier :** `Interface/civitrack_inscription.html`

**SHA :** `2f0cb82d64acba21f343cf7f4e65f6f8bb94b11e`

### 1. Vérification fonctionnelle

| Exigence | Résultat |
|---|---|
| Nom complet obligatoire | <badge color="success">OK</badge> |
| Email obligatoire + validation | <badge color="success">OK</badge> |
| Mot de passe obligatoire | <badge color="success">OK</badge> |
| Téléphone facultatif | <badge color="success">OK</badge> |
| Acceptation des conditions obligatoire | <badge color="success">OK</badge> |
| Inscription réservée au citoyen | <badge color="success">OK</badge> |
| Aucun choix Agent/Admin | <badge color="success">OK</badge> |
| Afficher/masquer mot de passe | <badge color="success">OK</badge> |
| Retour vers Connexion | <badge color="success">OK</badge> |

### 2. Vérification technique

- Validation des champs et messages d'erreur.
- Attributs ARIA et associations des erreurs.
- Navigation mobile avec focus trap, Escape et restauration du focus.
- Logo et Design System CiviTrack conservés.
- Hauteur `min-h-screen`, sans hauteur fixe de 1024px.
- Aucun stockage local des identifiants.
- Aucun appel API fictif.
- Aucun ID HTML dupliqué.
- Aucun lien `href="#"`.

### 3. API et démonstration

L'API Registration reste indisponible dans le backend actuel.

Le formulaire affiche correctement une notification indiquant qu'aucun compte n'a été créé. L'état de succès de démonstration est explicitement identifié comme fictif.

**Aucune correction de code obligatoire identifiée à ce stade.**

### 4. Validation restante

Il reste ta validation visuelle sur les six viewports :

1. 1440 × 900
2. 1024 × 768
3. 900 × 800
4. 768 × 900
5. 390 × 844
6. 360 × 800

<text color="secondary" size="sm">Statut actuel : code validé, validation visuelle en attente.</text>

Ma prochaine étape sera de marquer Inscription Approved dès que tu confirmes les six viewports.

## You

viewpoint mrigla

## ChatGPT

<badge color="success" size="lg">Approved</badge>

تم اعتماد **Inscription** رسميًا.

- Code review: Passed.
- Fonctionnalités et validation: Passed.
- Accessibilité et navigation mobile: Passed.
- Responsive: 6/6 viewports mriglin.
- API Registration: Gap documenté, aucun backend modifié.

## Inventory mis à jour

| Indicateur | Nombre |
|---|---:|
| Screen Templates | 24 |
| Approved | 12 |
| Under Review | 0 |
| Not Started | 12 |

**Prochaine étape de l'audit : Public Report Details.**

باش نراجعوه مقابل Use Cases وCahier de conception، ونحدّد إذا فما اختلاف بين الـspecification والـHTML قبل أي nouvelle approbation. <MemoryCite />

## You

abda

## ChatGPT

Bch نبداو بـ **A2: Public Report Details**، ونخليوه منفصل تماماً عن **Citizen Report Details** اللي راجعناه ووافقنا عليه قبل.

أول نتيجة ثابتة من الـ Master UI Specification: الشاشة هاذي مخصّصة للـ Visitor والـ Citizen، وتعرض فقط المعلومات العمومية: العنوان، الوصف، التصنيف، الموقع، الحالة، التواريخ، الصور العمومية، وStatus Timeline. ما تعرضش معلومات شخصية ولا Secret Tracking Code. والـ API الخاص بتفاصيل البلاغ العمومية ما زال API gap.

الـ HTML الحالي في مجلد `Interface` ما فيهش ملف مستقل للشاشة هاذي. الملف الموجود `civitrack_d_tails_du_signalement_citoyen.html` هو نسخة Citizen، وما نخلطوش بيناتهم لمجرد إنّ الزوز فيهم تفاصيل بلاغ.  

## 1. Mapping مع الـ UML والـ Cahier

<badge color="success">Cohérent</badge>

- **Use Case:** `UC03 – Consulter les détails d'un signalement`.
- **Acteur:** Visiteur. الـ Citoyen يرث صلاحيات الـ Visiteur، لذلك ينجم زادة يدخل للشاشة.
- **Navigation:** من Public Map بعد اختيار بلاغ، عبر Quick Preview.
- ما فماش Use Case مستقل لتعديل البلاغ أو التفاعل معاه في الـ Public Details. الشاشة للقراءة فقط.

هذا متوافق مع الـ Use Case Diagram الحالي. <FileCite ref="turn13file3" />

الـ Cahier يثبت زادة:
- الزائر ينجم يستعمل الوظائف العمومية من غير Authentication.
- البلاغات يلزمها Validation إدارية.
- البلاغات المرفوضة أو اللي ما زالت تستنى Validation ما تظهرش في Public Map.
- المعلومات تتعرض حسب صلاحيات الوصول.
<FileCite ref="turn13file9" />

## 2. البيانات المسموح بعرضها

حسب الـ Master UI Specification، المحتوى المطلوب هو:

| Section | المعلومات |
|---|---|
| Header | Title, Category, Status |
| Description | Description |
| Location | Address / Geographic Location |
| Dates | Creation date and relevant public dates |
| Photos | Public photos only |
| Status Timeline | Public status progression |
| Navigation | Back to Map |

**ملاحظة مهمة على الـ Class Diagram:**

الـ `Signalement` يحتوي على `titre`, `description`, `typeProbleme`, `statut`, `dateCreation`, `latitude`, `longitude`, `adresse`, و`codeSuivi`.

لكن الـ `codeSuivi` مخزّن كـ hash، وما عندوش حتى سبب باش يظهر في Public Details. كذلك الـ Class Diagram يربط `PieceJointe` بالـ Signalement وبالـ Intervention، ويحتوي على معلومات تصنيف الملفات. <FileCite ref="turn17file0" />

## 3. قواعد الخصوصية والـ Business Rules

هنا يلزمنا نكونوا دقيقين، خاطر الشاشة Public وما يلزمهاش تكشف بيانات داخلية.

**مسموح:**
- البلاغات اللي وصلت لمرحلة Validation.
- الحالات العمومية: `VALIDE`, `AFFECTE_AU_SERVICE_COMPETENT`, `INTERVENTION_PROGRAMMEE`, `EN_COURS_INTERVENTION`, `RESOLU`.
- معلومات البلاغ العمومية.
- صور مصنّفة ومسموح بعرضها للعموم.

**ممنوع:**
- `EN_ATTENTE_VALIDATION`, `REJETE`, `DOUBLON`.
- اسم المواطن، إيميله، هاتفه، أو معلومات حسابه.
- Secret Tracking Code.
- التعليقات أو الملاحظات الداخلية.
- هوية الموظف اللي قام بتغيير الحالة.
- تفاصيل الـ Assignment الداخلية.
- ملاحظات التدخل والملفات الخاصة.

ثمّة زوز نقاط يلزم نحسموهم قبل اعتماد التصميم:

1. **Status Timeline:** الـ Master Spec يطلب Timeline، لكن `HistoriqueStatut` يحتوي زادة على `commentaire` و`acteur`. ما عناش ترخيص بعرضهم للعموم. الاقتراح الآمن هو عرض الحالة والتاريخ فقط، دون التعليقات أو هوية الشخص.
2. **Photos Visibility:** الـ Class Diagram ما فيهش `isPublic` أو خاصية واضحة تحدد إذا الصورة Public أو Private. والـ `PieceJointe` تنجم تكون مرتبطة بتدخل داخلي. يلزم تحديد الصور المسموح بعرضها عبر سياسة واضحة، وما نعرضوش كل المرفقات آلياً.

## 4. Audit للـ HTML الموجود

راجعت زادة ملف Public Map الحالي:

`Interface/civitrack_carte_publique.html`

<badge color="warning">Navigation prototype</badge>

لقيت:
- Quick Preview موجودة.
- زر **Voir les détails** موجود.
- الرابط موجّه إلى `#/public/reports/{id}`.
- JavaScript يعرض رسالة Prototype عند الضغط، وما فماش شاشة Public Report Details فعلية في مجلد `Interface` الحالي.

الملف: [civitrack_carte_publique.html](https://github.com/Amuuuuuuuu/OOP-Project/blob/interface/html/Interface/civitrack_carte_publique.html)

إذن الـ Navigation target محدّد، أما الوجهة نفسها ما زالت غير منفّذة.

## 5. Backend Dependency

<badge color="warning">API Gap</badge>

الشاشة تحتاج Public Report Details API للقراءة فقط.

الـ API يلزمو يرجّع Public Data Projection، موش الـ `Signalement` entity كاملة. ويلزمو يضمن:
- عدم إرجاع `codeSuivi`.
- عدم إرجاع بيانات صاحب البلاغ.
- عدم إرجاع الملاحظات الداخلية.
- عدم إرجاع الملفات الخاصة.
- احترام الحالات المسموح بعرضها للعموم.

ما نبدّل حتى شيء في Models أو Services أو Controllers. نسجّل الـ API كـ gap فقط.

---

## نتيجة تدقيق A2

<box border radius="lg" padding={3} gap={2}>
  <row align="center" justify="between">
    **Public Report Details**
    <badge color="warning">Not Started</badge>
  </row>
  | محور المراجعة | النتيجة |
  |---|---|
  | Screen classification | Screen مستقلة |
  | Use Case mapping | UC03 |
  | Actor permissions | Cohérent |
  | Master UI Specification | محدّدة |
  | Class Diagram mapping | Cohérent مع قيود الخصوصية |
  | Actual HTML | غير موجود في Interface |
  | Backend | API Gap |
  | Open decisions | 2 |
</box>

**الخلاصة:** ما اكتشفناش Screen إضافية ولا Use Case ناقص بالنسبة لـ UC03. لكن قبل بناء الشاشة، يلزم تثبيت سياسة عرض الـ Timeline والصور العمومية. هاذم موش تفاصيل تجميلية، بل قواعد وصول للبيانات.

الخطوة التالية في الـ audit هي الانتقال إلى **Create Report Wizard** ومقارنة خطواته مع UC04–UC08 والـ Sequence Diagram، دون إنشاء أو تعديل أي ملف حالياً. <MemoryCite />

## You

abda

## ChatGPT

## A3. Create Report Wizard

نبدأ بمراجعة الـ Wizard مقابل الـ Cahier de conception، الـ Use Case Diagram، الـ Class Diagram، والـ HTML الموجود.

أولاً، المتطلبات الرسمية واضحة:

- الـ Visitor والـ Citizen ينجموا ينشؤوا Signalement، من غير إجبار الـ Visitor على إنشاء حساب.
- البيانات الأساسية: titre، description، type de problème، localisation géographique.
- الصور justificatives اختيارية.
- كل Signalement عندو référence unique.
- الـ Signalement المجهول عندو زادة code de suivi confidentiel، منفصل عن المرجع ومخزّن بصيغة hash.
- الـ Questionnaire يقدّر الأولوية الأولية فقط. القرار النهائي يبقى عند الـ Administrateur central.
- كل Signalement جديد يبدأ بـ `EN_ATTENTE_VALIDATION`.
- البلاغ المرفوض أو اللي يستنى Validation ما يظهرش في Public Map.

هاذم requirements من §2.1.1 و§2.1.2 من الـ Cahier، موش مجرد اختيارات تصميم. <FileCite ref="turn22file1" />

## 1. Mapping مع الـ Use Case Diagram

<badge color="success">Mapping cohérent</badge>

الـ Wizard يغطي الـ Use Cases الخمسة:

| Use Case | Fonctionnalité | Step |
|---|---|---|
| UC04 | Créer un signalement | Wizard كامل |
| UC05 | Localiser le problème | 2 |
| UC06 | Confirmer l'envoi | 5 → 6 |
| UC07 | Ajouter des photos | 4 |
| UC08 | Répondre au questionnaire | 3 |

والعلاقات UML متطابقة مع الـ parcours:

- UC05 وUC06 داخلين في UC04 كـ `include`.
- UC08 داخل في UC04 كـ `include`.
- UC07 امتداد اختياري `extend`.

ما اكتشفتش Use Case ناقص في هذا الـ Workflow. <FileCite ref="turn13file1" />

## 2. Mapping مع الـ Class Diagram

| Class / Attribute | استعماله في Wizard |
|---|---|
| `Signalement.titre` | Step 1 |
| `Signalement.description` | Step 1 |
| `Signalement.typeProbleme` | Step 1 |
| `Signalement.latitude / longitude` | Step 2 |
| `Signalement.adresse` | Step 2 |
| `Signalement.idOperation` | Idempotence |
| `Signalement.reference` | Confirmation |
| `Signalement.codeSuivi` | Anonymous confirmation |
| `Signalement.statut` | Initial status |
| `PieceJointe` | Step 4 |
| `HistoriqueStatut` | Initial status history |

الـ Class Diagram متوافق في أغلب الحقول الأساسية. لكن ظهرت بعض الاختلافات بين النموذج والـ HTML، نفصلها في النتائج. <FileCite ref="turn17file0" />

## 3. Audit للـ HTML الحالي

<text color="secondary" size="xs">Latest source fetched from branch interface/html</text>

- File: `Interface/civitrack_cr_er_un_signalement.html`
- SHA: `3cb1d34b25f9bbb897e74d841735cb678f367743`
- <Link url="https://github.com/Amuuuuuuuu/OOP-Project/blob/interface/html/Interface/civitrack_cr_er_un_signalement.html" title="Open current HTML source"/>

### Step 1: Description

<badge color="success">مطابق أساسياً</badge>

- Title وDescription وCategory موجودين.
- الحقول الثلاثة عندهم validation.
- تغيير Category يمسح إجابات Questionnaire القديمة، وهذا صحيح حتى ما تبقاش إجابات تخص تصنيف آخر.

**ملاحظة:** قائمة التصنيفات فيها خمسة اختيارات، بينما `TypeProbleme` في Class Diagram فيه ستة، ومنهم `FISSURE_CHAUSSEE`.

الـ UI ما فيهش اختيار مستقل لـ Fissure de chaussée. التصنيف العام `Dégradation de chaussée` ينجم يغطيها جزئياً، لكن ما يضمنش mapping واضح مع الـ Enum.

<badge color="warning">Point à réconcilier</badge>

### Step 2: Localisation

<badge color="warning">مطابق جزئياً</badge>

الموجود:
- GPS حقيقي باستعمال `navigator.geolocation`.
- Saisie manuelle للـ latitude والـ longitude.
- Validation للمدى الجغرافي.
- Adresse.
- اختيار Zone جغرافية اختياري.

لكن:

1. الضغط على الخريطة يضع Marker بصري فقط، وما يولّدش إحداثيات.
2. البحث عن عنوان لا يقوم بعملية Geocoding. ينسخ النص إلى خانة العنوان فقط.
3. اختيار Zone اختياري، بينما الـ Class Diagram يفرض أن كل Signalement مرتبط بـ Zone واحدة.

النقطتان الأولى والثانية موضحتان في Prototype، لكنهما يعنيان أن وظيفة اختيار الموقع على الخريطة ليست مكتملة.

بالنسبة للـ Zone، يمكن للـ Backend تحديدها انطلاقاً من الإحداثيات. يلزم فقط توثيق هذا القرار.

### Step 3: Questionnaire

<badge color="warning">API Gap</badge>

الموجود:
- Questionnaire يتبدل حسب Category.
- أنواع مختلفة للأسئلة: Single Choice, Multiple Choice, Boolean, Numeric, Text.
- Validation للأسئلة الإلزامية.
- Loading وError states.

المشكل هو أن الأسئلة موجودة مباشرة داخل JavaScript في `QUESTIONNAIRE_BY_CATEGORY`.

حسب الـ Master UI Specification، تعريف الـ Questionnaire والـ Version يلزم يجيوا من Backend.

إذن:
- التصميم والـ interactions موجودين.
- الأسئلة الحالية Demo Data.
- يلزم `GET Active Questionnaire` API.
- يلزم الاحتفاظ بالـ Version المستعملة وقت إنشاء البلاغ.

هذا API gap، موش سبب لإضافة Screen جديدة.

### Step 4: Photos

<badge color="success">مطابق وظيفياً للـ Prototype</badge>

- الصور اختيارية.
- File input وDrag & Drop.
- Preview محلي.
- حذف الصور.
- Metadata: اسم الملف، النوع، والوصف.
- MIME allowlist.
- حد 5MB موضح بوضوح أنه خاص بالـ Prototype، وليس قاعدة Backend.

ثمّة ملاحظة في الـ Class Diagram:

`CategoriePieceJointe` تحتوي على:
- `AVANT_INTERVENTION`
- `APRES_INTERVENTION`
- `AUTRE`

بينما الـ HTML يعرض:
- Vue d'ensemble
- Détail du dommage
- Contexte environnant

هاذم أقرب لأنواع زاوية الصورة، موش لنوع المرفق حسب الـ Enum.

يلزم توضيح هل الحقل يمثّل وصفاً إضافياً للصورة أو تصنيفاً فعلياً لـ `PieceJointe`. ما نغيّروش الـ Class Diagram بناءً على اختلاف تسمية في Prototype.

**Anonymous upload:** الصور تتعاين محلياً فقط. رفع صور البلاغ المجهول ما زال API gap، كما هو مسجل في الـ Master Specification.

### Step 5: Review

<badge color="success">موجود</badge>

- Summary للبيانات.
- إمكانية الرجوع لكل Step وتعديلها.
- عرض Questionnaire responses.
- عرض الصور.
- توضيح Mode d'envoi: Anonymous أو Citizen.

هذا يتوافق مع مبدأ المراجعة قبل التأكيد.

### Step 6: Submission

<badge color="warning">Prototype فقط</badge>

الموجود:
- Loading.
- Success.
- Error.
- Retry.
- `idOperation` يبقى نفسه أثناء Retry.
- Success يعرض Demo Reference وDemo Secret Code.

ما فماش `fetch()` أو `XMLHttpRequest` أو اتصال حقيقي بالـ Backend. والواجهة توضّح أن عملية الإرسال محاكاة.

لكن اكتشفت اختلافاً مهماً:

الـ Sequence Diagram V6 يفرض أن `idOperation` يكون UUID، ويبقى ثابتاً أثناء إعادة المحاولة، ويتجدد بعد نجاح مؤكد أو إنشاء Form جديد.

الـ HTML يستعمل:

`'OP-' + Date.now() + '-74A2'`

هذا ليس UUID.

الـ Retry يحافظ على القيمة، لكن طريقة التوليد لا تطابق الـ Sequence Diagram. كذلك الـ Success الحالي يعرض قيماً ثابتة Demo، ولا يثبت أن عملية الإنشاء نجحت فعلاً.

هذا اختلاف في تنفيذ الـ UI عن الـ Sequence، ويلزم تصحيحه قبل ربط الواجهة بالـ Backend. <FileCite ref="turn26file1" />

## 4. Business Rules لم نجدها ممثلة بالكامل

| Rule | النتيجة |
|---|---|
| Anonymous creation بدون حساب | موجود كـ Prototype Mode |
| Citizen creation مرتبط بالحساب | موجود كـ Prototype Mode |
| Reference unique | Demo فقط |
| Secret Code للـ Anonymous | Demo فقط |
| Secret Code مخزّن Hash | Backend requirement |
| Initial Status = `EN_ATTENTE_VALIDATION` | غير ظاهر في الواجهة |
| Initial Status History | غير منفّذ في الواجهة |
| Questionnaire priority estimate | الأسئلة موجودة، لكن حساب التقدير غير واضح |
| Final Priority يحددها Admin | قاعدة محفوظة في التصميم، وليست قراراً للمواطن |

ملاحظة: عدم ظهور `EN_ATTENTE_VALIDATION` في الواجهة لا يعني أن قاعدة Backend غير موجودة. لكن تأكيد الإرسال يلزمو يوضح للمستخدم أن البلاغ أُرسل وينتظر Validation، بعد نجاح حقيقي.

---

## 5. سجل نتائج Audit A3

<box border radius="lg" padding={3} gap={3}>
  <row align="center" justify="between">
    **Create Report Wizard**
    <badge color="warning">Audit findings</badge>
  </row>
  <divider color="subtle"/>
  <title size="2xl" color="success" tabularNums>6</title>
  <text color="secondary" size="xs">نقاط متوافقة أو منفذة أساسياً</text>
  <divider color="subtle"/>
  **النقاط التي تحتاج معالجة أو توثيق**
  <list marker="number" gap={2}>
    <list-item>إضافة أو توضيح Mapping مستقل لـ `FISSURE_CHAUSSEE`.</list-item>
    <list-item>استكمال Map Selection، أو إبقاؤها معلنة كـ Prototype غير متصل.</list-item>
    <list-item>ربط Questionnaire بالـ Backend مع Versioning.</list-item>
    <list-item>توضيح Mapping بين Photo Categories و`CategoriePieceJointe`.</list-item>
    <list-item>توليد UUID حقيقي لـ `idOperation` وفق Sequence V6.</list-item>
    <list-item>إظهار حالة انتظار Validation بعد نجاح الإرسال الفعلي.</list-item>
  </list>
  <divider color="subtle"/>
  **API Gaps**
  - Questionnaire GET + Version.
  - Anonymous photo upload.
  - Geocoding / map location integration.
  - Actual submission flow and generated tracking credentials.
</box>

**القرار:** الـ Wizard سبق ونجح في المراجعة البصرية للـ Viewports الستة، لكن الـ Audit الوظيفي كشف اختلافات لم تكن ظاهرة في المراجعة البصرية. لذلك نحتفظ بالموافقة البصرية السابقة، ونسجل A3 كـ **Under Review من ناحية المتطلبات والتكامل** إلى حين حسم النقاط الست. ما نبدّل حتى ملف أو Backend حالياً.

الـ Sequence Diagram V6 يبقى المرجع الأساسي للـ submission، والـ Master UI Specification يبقى المرجع الأساسي للـ UI.

**المرحلة التالية: A4 Anonymous Tracking**، ونراجع خصوصاً UC09 وUC10، سرية Secret Code، وربط البلاغ بالحساب عبر UC16.

## You

abda

## ChatGPT

## A4. Anonymous Tracking

نراجع توا شاشة **Suivi anonyme**، مع التركيز على ثلاث حاجات: التحقق من هوية صاحب البلاغ، حماية الـ Secret Code، وإمكانية ربط البلاغ بحساب Citizen لاحقاً.

القاعدة الأساسية في الـ Cahier de conception §2.1.1 واضحة: الـ Visitor اللي أنشأ Signalement مجهول لازم ينجم يربطو بحسابو لاحقاً، بعد التحقق من الـ Reference والـ Code de suivi الشخصي. والـ Secret Code لازم يبقى منفصل عن الـ Reference ومخزّن بصيغة Hash. <FileCite ref="turn33file1" />

## 1. Mapping مع Use Case Diagram

<badge color="success">Mapping cohérent</badge>

الـ Workflow يتوزّع هكّا:

| Use Case | المسؤولية | النتيجة |
|---|---|---|
| UC09 | Suivre un signalement anonyme | A4 |
| UC10 | Vérifier Reference + Secret Code | `include` داخل UC09 |
| UC16 | Lier un signalement anonyme au compte | عملية إضافية بعد Authentication |

نقطة مهمّة: UC16 تابع للـ Citizen، موش للـ Visitor. يعني ربط البلاغ يتطلب حساب Citizen مصادق عليه، وبعدها التحقق من بيانات البلاغ المجهول.

هذا التقسيم موجود في Use Case Diagram، والـ Master UI Specification يذكر `Link to Account` ضمن Actions متاع A4. <FileCite ref="turn33file4" />

## 2. Audit للـ HTML الحالي

<text color="secondary" size="xs">Latest source fetched from branch interface/html</text>

- File: `Interface/civitrack_suivi_anonyme.html`
- SHA: `3a68966bf08c8df9d0618aab55565168a922e465`
- <Link url="https://github.com/Amuuuuuuuu/OOP-Project/blob/interface/html/Interface/civitrack_suivi_anonyme.html" title="Open current HTML source"/>

### A. Formulaire de suivi

<badge color="success">مطابق</badge>

- Reference obligatoire.
- Secret Code obligatoire.
- Reference عندها Format Validation.
- Secret Code مخفي افتراضياً.
- Show/Hide Password موجود.
- الحقول عندها Labels وError messages.
- `autocomplete="off"` للـ Reference والـ Secret Code.

الـ Reference Format المستعمل:

`CT-AAAA-NNNNN`

والـ Regex يقبل بين 4 و6 أرقام في الجزء الأخير.

### B. Sécurité du Secret Code

<badge color="success">مطابق على مستوى UI</badge>

تحققت من النقاط التالية:

- Secret Code لا يظهر في URL.
- لا يوجد `localStorage`.
- لا يوجد `sessionStorage`.
- لا يوجد `fetch()` أو `XMLHttpRequest`.
- لا يوجد حفظ محلي للـ Secret Code.
- الحقل لا يملأ نفسه تلقائياً.

الـ HTML يذكر بوضوح أن التحقق من `reference + codeSuivi` والـ Rate Limiting مسؤولية Backend.

**ملاحظة أمنية:** `autocomplete="off"` وحدها لا تضمن حماية السر في كل المتصفحات. الحماية الحقيقية يلزمها كذلك Backend verification، وعدم تسجيل الـ Secret Code في Logs، وتطبيق Rate Limiting.

### C. Loading / Error States

<badge color="success">موجودة</badge>

الـ HTML يحتوي على:

- Loading أثناء التحقق.
- Generic Authentication Error.
- Network Error.
- Retry.
- تعطيل زر Submit أثناء Loading.
- منع تكرار Submit أثناء نفس العملية.

الـ Generic Error مناسب أمنياً، لأنه ما يكشفش إذا الـ Reference صحيحة والـ Code غالط، أو إذا البلاغ غير موجود.

لكن الـ Network Error موجود كـ Demo State فقط، موش نتيجة Network Request حقيقية.

### D. Résultat du suivi

<badge color="success">Structure موجودة</badge>

الـ Success Preview يحتوي على:

- Reference.
- Current Status.
- Report Title.
- Creation Date.
- Public Status Timeline.
- Description.
- Category.
- Public Location.
- Public Photos.
- View Public Details.
- Link to Account.
- Back to Map.

الـ Preview واضح أنه Demo Data، وما يدّعيش تحميل بيانات حقيقية.

**نقطة إيجابية:** المعلومات المعروضة في Preview هي معلومات عمومية، وما لاحظتش عرض اسم صاحب البلاغ أو معلومات حسابه أو Secret Code.

### E. Link to Account

<badge color="warning">غير منفّذ وظيفياً</badge>

الزر موجود، لكن عند الضغط عليه يعرض Toast:

> Lier à mon compte (prototype) : nécessite une connexion citoyenne et la prise en charge backend du suivi anonyme.

إذن الزر حالياً لا:
- يفتح Login.
- يتحقق من Authentication.
- يربط Signalement بالحساب.
- يعرض نتيجة نجاح أو فشل الربط.

هذا يعني أن UC16 موجود في الـ UML والـ Master Specification، لكن الـ Workflow الخاص به غير منفّذ في HTML.

وهنا يلزمنا نفرّق بين وجود الزر وبين تنفيذ Use Case. الزر وحده لا ينجز عملية الربط، مهما كان متحمساً.

### F. Navigation

- رابط Public Details موجود.
- رابط العودة إلى Public Map موجود.
- Mobile Navigation Drawer موجود.
- Focus Trap وEscape وFocus Restore موجودين.
- ما لقيتش `href="#"` فارغ.
- ما لقيتش Duplicate HTML IDs.

الروابط حالياً Prototype Navigation، وليست Navigation متصلة بـ Router فعلي.

## 3. مقارنة الـ Business Rules

| Requirement | HTML | النتيجة |
|---|---|---|
| Reference + Secret Code | موجود | مطابق |
| Secret Code منفصل عن Reference | موجود | مطابق |
| Secret Code لا يظهر في URL | لا URL parameter | مطابق |
| Secret Code مخزّن Hash | Backend responsibility | API gap |
| Verification قبل عرض البيانات | لا يوجد Backend | API gap |
| Generic invalid credentials error | موجود | مطابق |
| Rate Limiting | غير موجود | API gap |
| Tracking history | Demo Preview | Prototype |
| Public Details navigation | Prototype | جزئي |
| Link anonymous report to account | Toast فقط | غير منفّذ |
| Authenticated Citizen required for linking | غير منفّذ | API gap |

الـ Cahier يثبت أن البلاغ المجهول عنده Reference عامة وSecret Code منفصل، والـ Secret Code محفوظ بصيغة Hash. كما يفرض إمكانية ربط البلاغ لاحقاً بحساب Citizen بعد التحقق من الاثنين. <FileCite ref="turn33file2" />

## 4. API Gaps

هذه هي الوظائف التي يلزمها دعم Backend، من غير تغيير Models أو Services أو Controllers حالياً:

1. `POST /api/public/signalements/tracking`
   - استقبال Reference وSecret Code.
   - التحقق من Hash.
   - إرجاع البيانات المسموح بعرضها فقط.

2. Rate Limiting
   - الحد من محاولات التخمين.
   - منع محاولات التحقق المتكررة.

3. Anonymous Report Linking
   - Authentication للـ Citizen.
   - التحقق من Reference وSecret Code.
   - ربط Signalement بالحساب.
   - منع ربط نفس البلاغ بحسابات متعددة دون سياسة واضحة.
   - إرجاع نتيجة نجاح أو خطأ.

4. Tracking History
   - جلب Status History من Backend.
   - إرجاع Public Data فقط.
   - عدم تسريب التعليقات الداخلية أو بيانات الموظفين.

---

## 5. نتيجة Audit A4

<box border radius="lg" padding={3} gap={3}>
  <row align="center" justify="between">
    **Anonymous Tracking**
    <badge color="warning">Under Review</badge>
  </row>
  <divider color="subtle"/>
  <row justify="between">
    **UI structure**
    <badge color="success">Present</badge>
  </row>
  <row justify="between">
    **Reference / Secret Code validation**
    <badge color="success">Present</badge>
  </row>
  <row justify="between">
    **Privacy conventions**
    <badge color="success">Present in UI</badge>
  </row>
  <row justify="between">
    **Tracking API**
    <badge color="warning">Missing</badge>
  </row>
  <row justify="between">
    **UC16 Account Linking**
    <badge color="warning">Missing</badge>
  </row>
  <row justify="between">
    **Actual tracking data**
    <badge color="warning">Demo only</badge>
  </row>
  <divider color="subtle"/>
  **Audit findings**
  - لا يوجد خلل واضح في تصميم Formulaire.
  - لا يوجد تسريب واضح للـ Secret Code في HTML.
  - UC09 وUC10 ممثلان على مستوى الواجهة.
  - UC16 غير مكتمل وظيفياً.
  - Tracking API وLinking API مسجلان كـ API gaps.
</box>

**القرار:** نحتفظ بالموافقة البصرية السابقة على A4، لكن لا نعتبر الشاشة مكتملة وظيفياً. تبقى Under Review في الـ Audit إلى حين معالجة UC16 وتوفير API. لا يلزم إنشاء Screen جديدة لعملية الربط حالياً؛ تنجم تكون Flow يبدأ من A4 ويمر عبر Connexion ثم يرجع لعملية الربط.

الخطوة التالية: **A5 Connexion**، ونراجع خصوصاً Authentication، حالات الحساب غير النشط، صلاحيات الأدوار، والعودة إلى عملية ربط البلاغ المجهول بعد تسجيل الدخول.