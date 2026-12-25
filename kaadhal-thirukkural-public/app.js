(() => {
  "use strict";

  const PAGE_SIZE = 24;
  const OFFICIAL_SITE_URL = "https://ancient-mountain-5bb4.govindharaj716.workers.dev/";
  const APK_RELEASE = {
    fileName: "Kaadhal-Thirukkural-Final-Debug.apk",
    versionName: "1.0",
    versionCode: 1,
    sizeLabel: "36.99 MB (35.28 MiB)",
    sha256: "8bd5481f942ef84863d375cb5a2a489e3390f642cbb501e0cb2f9f20cb23a07c",
    // Set to your verified HTTPS Cloudflare R2 or GitHub Releases URL after uploading the 35.28 MiB APK.
    // Intentionally left blank so visitors are never linked to an old APK or an invented URL.
    downloadUrl: ""
  };

  const COLLECTIONS = {
    original: {
      id: "original",
      hashPrefix: "orig",
      title: "நம்முடைய காதல் திருக்குறள்",
      shortTitle: "காதல் திருக்குறள்",
      datasetUrl: "data/original_kaadhal_1330.json",
      subtitle: "படைப்பாளர்: கோவிந்தராஜ் – தர்மபுரி, தமிழ்நாடு. • 10 பிரிவுகள் • பொருள், விளக்கம், வாழ்வியல் எடுத்துக்காட்டு & நெறி",
      sections: [
        { id: "all", title: "அனைத்தும்", subtitle: "நம்முடைய காதல் திருக்குறளின் அனைத்து 10 பிரிவுகளிலும் உள்ள 1,330 அசல் குறள்கள்" },
        { id: "orig_kaadhal", title: "காதல்", subtitle: "பார்வையும் சிரிப்பும் இதயத்தில் விதைக்கும் இனிய நேசம் (133 குறள்கள்)" },
        { id: "orig_kaadhal_tholvi", title: "காதல் தோல்வி", subtitle: "சிதைந்த கனவுகளிலும் மனம் கற்றுக்கொள்ளும் வலிமை (133 குறள்கள்)" },
        { id: "orig_pirivu", title: "பிரிவு", subtitle: "தூரம் பிரித்தாலும் நெஞ்சில் மாறாத நெருக்கம் (133 குறள்கள்)" },
        { id: "orig_yekkam", title: "ஏக்கம்", subtitle: "காணத் துடிக்கும் விழிகளின் ஆழமான தவிப்பு (133 குறள்கள்)" },
        { id: "orig_ninaivugal", title: "நினைவுகள்", subtitle: "காலம் அழிக்க முடியாத இனிமைத் தடயங்கள் (133 குறள்கள்)" },
        { id: "orig_unarvugal", title: "உணர்வுகள்", subtitle: "வார்த்தைகள் சொல்லத் தயங்கும் மென்மையான இதய அதிர்வு (133 குறள்கள்)" },
        { id: "orig_manavunarvu", title: "மன உணர்ச்சி", subtitle: "மகிழ்ச்சி, சினம், கண்ணீர் மற்றும் மன அமைதியின் ஆழம் (133 குறள்கள்)" },
        { id: "orig_paasam", title: "பாசம்", subtitle: "எதிர்பார்ப்பின்றி அரவணைக்கும் தூய அன்பின் கரம் (133 குறள்கள்)" },
        { id: "orig_uravugal", title: "உறவுகள்", subtitle: "மன்னிப்பும் புரிதலும் வளர்க்கும் நீடித்த பிணைப்பு (133 குறள்கள்)" },
        { id: "orig_vaazhkkai", title: "வாழ்க்கை", subtitle: "வலிகளையும் அனுபவங்களையும் ஒளியாக மாற்றும் பயணம் (133 குறள்கள்)" }
      ]
    },
    thiruvalluvar: {
      id: "thiruvalluvar",
      hashPrefix: "tv",
      title: "திருவள்ளுவர் திருக்குறள்",
      shortTitle: "திருவள்ளுவர்",
      datasetUrl: "data/thirukkural_1330.json",
      subtitle: "மூல ஆசிரியர்: திருவள்ளுவர் • திட்டத் தொகுப்பு: சு. கோவிந்தராஜன் (Govindharaj) • 3 பால்கள் • 133 அதிகாரங்கள்",
      sections: [
        { id: "all", title: "அனைத்தும்", subtitle: "திருவள்ளுவர் அருளிய அனைத்து 3 பால்களிலும் உள்ள 1,330 குறள்கள் (133 அதிகாரங்கள்)" },
        { id: "tv_arathuppal", title: "அறத்துப்பால்", subtitle: "குறள்கள் 1–380 • அறத்தின் வழி வாழும் நெறிகள் (380 குறள்கள்)" },
        { id: "tv_porutpal", title: "பொருட்பால்", subtitle: "குறள்கள் 381–1080 • ஆட்சி, நட்பு, கல்வி மற்றும் வாழ்வியல் அறிவு (700 குறள்கள்)" },
        { id: "tv_kamathuppal", title: "காமத்துப்பால்", subtitle: "குறள்கள் 1081–1330 • அகப்பொருளும் அன்பின் ஆழமும் (250 குறள்கள்)" }
      ]
    }
  };

  // Runtime state for both collections
  const store = {
    original: { items: [], byNumber: new Map(), sectionMap: new Map(), chapterCount: 0, loaded: false, error: null },
    thiruvalluvar: { items: [], byNumber: new Map(), sectionMap: new Map(), chapterCount: 0, loaded: false, error: null }
  };

  for (const colKey of Object.keys(COLLECTIONS)) {
    store[colKey].sectionMap = new Map(COLLECTIONS[colKey].sections.map((s) => [s.id, s.title]));
  }

  let activeCollection = "original";
  let activeSection = "all";
  let activeChapter = "";
  let searchQuery = "";
  let currentPage = 1;
  let filteredKurals = [];
  let openKuralNumber = null;
  let toastTimer = null;

  // DOM References
  const el = {
    statTotalAll: document.getElementById("stat-total-all"),
    statOriginalCount: document.getElementById("stat-original-count"),
    statTvCount: document.getElementById("stat-tv-count"),
    statChaptersLabel: document.getElementById("stat-chapters-label"),
    statChapters: document.getElementById("stat-chapters"),
    tabOriginal: document.getElementById("tab-original"),
    tabThiruvalluvar: document.getElementById("tab-thiruvalluvar"),
    tabOriginalSub: document.getElementById("tab-original-sub"),
    tabTvSub: document.getElementById("tab-tv-sub"),
    activeCollectionMeta: document.getElementById("active-collection-meta"),
    dailySection: document.getElementById("daily-section"),
    dailyCollectionBadge: document.getElementById("daily-collection-badge"),
    dailyNumberBadge: document.getElementById("daily-number-badge"),
    dailySectionChapter: document.getElementById("daily-section-chapter"),
    dailyLine1: document.getElementById("daily-line1"),
    dailyLine2: document.getElementById("daily-line2"),
    dailyMeaning: document.getElementById("daily-meaning"),
    dailyReadBtn: document.getElementById("daily-read-btn"),
    dailyCopyBtn: document.getElementById("daily-copy-btn"),
    randomBtn: document.getElementById("random-kural-btn"),
    searchInput: document.getElementById("search-input"),
    clearSearchBtn: document.getElementById("clear-search-btn"),
    jumpForm: document.getElementById("jump-form"),
    jumpInput: document.getElementById("jump-input"),
    chapterSelect: document.getElementById("chapter-select"),
    resultSummary: document.getElementById("result-summary"),
    sectionPills: document.getElementById("section-pills"),
    activeSectionSubtitle: document.getElementById("active-section-subtitle"),
    statusBanner: document.getElementById("status-banner"),
    kuralsContainer: document.getElementById("kurals-container"),
    paginationBar: document.getElementById("pagination-bar"),
    prevPageBtn: document.getElementById("prev-page-btn"),
    nextPageBtn: document.getElementById("next-page-btn"),
    pageIndicator: document.getElementById("page-indicator"),
    copySiteUrlBtn: document.getElementById("copy-site-url-btn"),
    dialog: document.getElementById("kural-dialog"),
    dialogCollectionBadge: document.getElementById("dialog-collection-badge"),
    dialogCloseBtn: document.getElementById("dialog-close-btn"),
    dialogTitle: document.getElementById("dialog-title"),
    dialogChapter: document.getElementById("dialog-chapter"),
    dialogLine1: document.getElementById("dialog-line1"),
    dialogLine2: document.getElementById("dialog-line2"),
    dialogAuthorLine: document.getElementById("dialog-author-line"),
    dialogMeaning: document.getElementById("dialog-meaning"),
    dialogExplanationBlock: document.getElementById("dialog-explanation-block"),
    dialogExplanation: document.getElementById("dialog-explanation"),
    dialogExampleBlock: document.getElementById("dialog-example-block"),
    dialogExample: document.getElementById("dialog-example"),
    dialogLessonBlock: document.getElementById("dialog-lesson-block"),
    dialogLesson: document.getElementById("dialog-lesson"),
    dialogAttribution: document.getElementById("dialog-attribution"),
    dialogPrevBtn: document.getElementById("dialog-prev-btn"),
    dialogNextBtn: document.getElementById("dialog-next-btn"),
    dialogCopyBtn: document.getElementById("dialog-copy-btn"),
    dialogShareBtn: document.getElementById("dialog-share-btn"),
    toast: document.getElementById("toast")
  };

  function getActiveMeta() {
    return COLLECTIONS[activeCollection];
  }

  function getActiveData() {
    return store[activeCollection];
  }

  function getChapterKey(kural) {
    return `${kural.sectionId}|${kural.chapterNumber}|${kural.chapterName}`;
  }

  function showToast(message) {
    el.toast.textContent = message;
    el.toast.hidden = false;
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(() => {
      el.toast.hidden = true;
    }, 2600);
  }

  function buildShareText(kural, colId = activeCollection) {
    const meta = COLLECTIONS[colId];
    const secTitle = store[colId].sectionMap.get(kural.sectionId) || kural.paalName || "";
    const parts = [
      "காதல் திருக்குறள்",
      meta.title,
      kural.originalAuthor ? `மூல ஆசிரியர்: ${kural.originalAuthor}` : "",
      kural.creatorAttribution || "சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா",
      `குறள் எண்: ${kural.kuralNumber}${secTitle ? " • " + secTitle : ""}`,
      `அதிகாரம்: ${kural.chapterName}`,
      "",
      kural.line1,
      kural.line2,
      "",
      `பொருள்: ${kural.meaning}`
    ].filter((line, i, arr) => !(line === "" && arr[i - 1] === ""));
    return parts.join("\n").replace(/\n{3,}/g, "\n\n");
  }

  async function copyText(text, okMsg) {
    try {
      if (navigator.clipboard && window.isSecureContext) {
        await navigator.clipboard.writeText(text);
      } else {
        const area = document.createElement("textarea");
        area.value = text;
        area.setAttribute("readonly", "");
        area.style.position = "fixed";
        area.style.left = "-9999px";
        document.body.appendChild(area);
        area.select();
        document.execCommand("copy");
        document.body.removeChild(area);
      }
      showToast(okMsg);
    } catch {
      showToast("நகலெடுக்க முடியவில்லை. மீண்டும் முயற்சிக்கவும்.");
    }
  }

  function shareKuralLink(kural, colId = activeCollection) {
    const url = new URL(window.location.href);
    url.searchParams.set("col", colId);
    url.hash = `${COLLECTIONS[colId].hashPrefix}-${kural.kuralNumber}`;
    const text = buildShareText(kural, colId);
    if (navigator.share) {
      navigator.share({
        title: `${COLLECTIONS[colId].title} #${kural.kuralNumber}`,
        text,
        url: url.toString()
      }).catch((err) => {
        if (err && err.name === "AbortError") return;
        copyText(`${text}\n\n${url.toString()}`, "குறள் மற்றும் இணைப்பு நகலெடுக்கப்பட்டது.");
      });
    } else {
      copyText(`${text}\n\n${url.toString()}`, "குறள் மற்றும் இணைப்பு நகலெடுக்கப்பட்டது.");
    }
  }

  function updateGlobalStats() {
    const origCount = store.original.items.length;
    const tvCount = store.thiruvalluvar.items.length;
    const total = origCount + tvCount;
    el.statTotalAll.textContent = total > 0 ? total.toLocaleString("en-US") : "—";
    el.statOriginalCount.textContent = store.original.loaded ? origCount.toLocaleString("en-US") : "—";
    el.statTvCount.textContent = store.thiruvalluvar.loaded ? tvCount.toLocaleString("en-US") : "—";

    const activeData = getActiveData();
    if (activeData.loaded) {
      el.statChapters.textContent = activeData.chapterCount.toLocaleString("en-US");
      el.statChaptersLabel.textContent =
        activeCollection === "thiruvalluvar" ? "அதிகாரங்கள் (திருக்குறள்)" : "அதிகாரப் பிரிவுகள்";
    } else {
      el.statChapters.textContent = "—";
    }

    if (store.original.loaded) {
      el.tabOriginalSub.textContent = `${origCount.toLocaleString("en-US")} குறள்கள் • 10 பிரிவுகள் • பொருள், விளக்கம், எடுத்துக்காட்டு & நெறி`;
    }
    if (store.thiruvalluvar.loaded) {
      el.tabTvSub.textContent = `${tvCount.toLocaleString("en-US")} குறள்கள் • 3 பால்கள் • ${store.thiruvalluvar.chapterCount} அதிகாரங்கள் • பொருள் & விளக்கம்`;
    }
  }

  function updateCollectionTabsUI() {
    const isOrig = activeCollection === "original";
    el.tabOriginal.classList.toggle("active", isOrig);
    el.tabOriginal.setAttribute("aria-selected", String(isOrig));
    el.tabThiruvalluvar.classList.toggle("active", !isOrig);
    el.tabThiruvalluvar.setAttribute("aria-selected", String(!isOrig));
    el.activeCollectionMeta.textContent = getActiveMeta().subtitle;
  }

  function switchCollection(colId, updateUrl = true) {
    if (!COLLECTIONS[colId]) return;
    activeCollection = colId;
    activeSection = "all";
    activeChapter = "";
    currentPage = 1;

    if (updateUrl) {
      const url = new URL(window.location.href);
      url.searchParams.set("col", colId);
      if (/^#(orig|tv|kural)-\d+$/.test(url.hash)) {
        url.hash = "";
      }
      history.replaceState(null, "", url.pathname + url.search + url.hash);
    }

    updateCollectionTabsUI();
    updateGlobalStats();

    const data = getActiveData();
    if (data.error) {
      el.dailySection.hidden = true;
      el.kuralsContainer.replaceChildren();
      el.paginationBar.hidden = true;
      el.sectionPills.replaceChildren();
      el.activeSectionSubtitle.textContent = "";
      el.statusBanner.classList.add("error");
      el.statusBanner.textContent = `${getActiveMeta().title} தரவுக்கோப்பை (${getActiveMeta().datasetUrl}) ஏற்ற முடியவில்லை.`;
      el.statusBanner.hidden = false;
      el.resultSummary.textContent = "தரவு ஏற்றல் தோல்வி";
      return;
    }

    if (!data.loaded) {
      el.statusBanner.classList.remove("error");
      el.statusBanner.textContent = `${getActiveMeta().title} ஏற்றப்படுகின்றன…`;
      el.statusBanner.hidden = false;
      return;
    }

    renderSectionPills();
    populateChapterSelect();
    renderDailySpotlight();
    applyFilters();
  }

  function renderSectionPills() {
    const meta = getActiveMeta();
    const data = getActiveData();
    const frag = document.createDocumentFragment();
    for (const sec of meta.sections) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.role = "tab";
      btn.className = "section-pill" + (activeSection === sec.id ? " active" : "");
      btn.setAttribute("aria-selected", String(activeSection === sec.id));
      const count = sec.id === "all"
        ? data.items.length
        : data.items.filter((k) => k.sectionId === sec.id).length;
      btn.textContent = `${sec.title} (${count})`;
      btn.addEventListener("click", () => {
        activeSection = sec.id;
        activeChapter = "";
        populateChapterSelect();
        currentPage = 1;
        renderSectionPills();
        applyFilters();
      });
      frag.appendChild(btn);
    }
    el.sectionPills.replaceChildren(frag);
    const current = meta.sections.find((s) => s.id === activeSection) || meta.sections[0];
    el.activeSectionSubtitle.textContent = current.subtitle;
  }

  function populateChapterSelect() {
    const data = getActiveData();
    const source = activeSection === "all"
      ? data.items
      : data.items.filter((k) => k.sectionId === activeSection);

    const chaptersMap = new Map();
    for (const k of source) {
      const key = getChapterKey(k);
      if (!chaptersMap.has(key)) {
        const secLabel = data.sectionMap.get(k.sectionId) || k.paalName || "";
        const prefix = activeCollection === "thiruvalluvar"
          ? `${k.chapterNumber}. `
          : "";
        chaptersMap.set(key, {
          key,
          label: activeSection === "all" && secLabel
            ? `${secLabel} — ${prefix}${k.chapterName}`
            : `${prefix}${k.chapterName}`
        });
      }
    }

    const frag = document.createDocumentFragment();
    const allOpt = document.createElement("option");
    allOpt.value = "";
    allOpt.textContent = `அனைத்து அதிகாரங்கள் (${chaptersMap.size})`;
    frag.appendChild(allOpt);

    for (const ch of chaptersMap.values()) {
      const opt = document.createElement("option");
      opt.value = ch.key;
      opt.textContent = ch.label;
      if (ch.key === activeChapter) opt.selected = true;
      frag.appendChild(opt);
    }
    el.chapterSelect.replaceChildren(frag);
  }

  function renderDailySpotlight() {
    const data = getActiveData();
    if (!data.loaded || data.items.length === 0) {
      el.dailySection.hidden = true;
      return;
    }
    const now = new Date();
    const dayKey = Math.floor(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()) / 86400000);
    const kural = data.items[Math.abs(dayKey) % data.items.length];
    const secTitle = data.sectionMap.get(kural.sectionId) || kural.paalName || "";

    el.dailyCollectionBadge.textContent = getActiveMeta().shortTitle;
    el.dailyNumberBadge.textContent = `குறள் எண்: ${kural.kuralNumber}`;
    el.dailySectionChapter.textContent = `${secTitle} • அதிகாரம்: ${kural.chapterName}`;
    el.dailyLine1.textContent = kural.line1;
    el.dailyLine2.textContent = kural.line2;
    el.dailyMeaning.textContent = kural.meaning || "";
    el.dailyReadBtn.onclick = () => openDialog(kural.kuralNumber, activeCollection);
    el.dailyCopyBtn.onclick = () => copyText(buildShareText(kural, activeCollection), "திருக்குறள் நகலெடுக்கப்பட்டது.");
    el.dailySection.hidden = false;
  }

  function applyFilters() {
    const data = getActiveData();
    const q = searchQuery.trim().toLowerCase();
    const isDigits = /^\d+$/.test(q);
    const targetNum = isDigits ? Number(q) : null;

    filteredKurals = data.items.filter((k) => {
      if (activeSection !== "all" && k.sectionId !== activeSection) return false;
      if (activeChapter && getChapterKey(k) !== activeChapter) return false;
      if (!q) return true;
      if (isDigits) {
        return k.kuralNumber === targetNum || String(k.kuralNumber).includes(q);
      }
      const haystack = [
        k.line1,
        k.line2,
        k.meaning,
        k.chapterName,
        k.paalName || "",
        k.explanation || "",
        k.realLifeExample || "",
        k.lifeLesson || "",
        k.originalAuthor || "",
        data.sectionMap.get(k.sectionId) || ""
      ].join(" ").toLowerCase();
      return haystack.includes(q);
    });

    el.clearSearchBtn.hidden = q.length === 0;
    const totalPages = Math.max(1, Math.ceil(filteredKurals.length / PAGE_SIZE));
    if (currentPage > totalPages) currentPage = totalPages;
    renderCurrentPage(totalPages);
  }

  function createKuralCard(kural) {
    const data = getActiveData();
    const secTitle = data.sectionMap.get(kural.sectionId) || kural.paalName || "";
    const card = document.createElement("article");
    card.className = "kural-card";
    card.id = `card-${activeCollection}-${kural.kuralNumber}`;

    const top = document.createElement("div");
    top.className = "card-top";

    const numPill = document.createElement("span");
    numPill.className = "number-pill";
    numPill.textContent = `குறள் ${kural.kuralNumber}`;

    const chap = document.createElement("span");
    chap.className = "card-chapter";
    chap.textContent = secTitle ? `${secTitle} • ${kural.chapterName}` : kural.chapterName;

    top.append(numPill, chap);

    const couplet = document.createElement("blockquote");
    couplet.className = "kural-couplet card-couplet";
    const l1 = document.createElement("span");
    l1.textContent = kural.line1;
    const l2 = document.createElement("span");
    l2.textContent = kural.line2;
    couplet.append(l1, l2);

    const meaning = document.createElement("p");
    meaning.className = "card-meaning";
    meaning.textContent = kural.meaning || "";

    const actions = document.createElement("div");
    actions.className = "card-actions";

    const readBtn = document.createElement("button");
    readBtn.type = "button";
    readBtn.className = "btn-primary";
    readBtn.textContent = "முழு விளக்கம்";
    readBtn.addEventListener("click", () => openDialog(kural.kuralNumber, activeCollection));

    const copyBtn = document.createElement("button");
    copyBtn.type = "button";
    copyBtn.className = "btn-outline";
    copyBtn.textContent = "நகலெடு";
    copyBtn.addEventListener("click", () => copyText(buildShareText(kural, activeCollection), "திருக்குறள் நகலெடுக்கப்பட்டது."));

    actions.append(readBtn, copyBtn);
    card.append(top, couplet, meaning, actions);
    return card;
  }

  function renderCurrentPage(totalPages) {
    const data = getActiveData();
    el.resultSummary.textContent = `கிடைத்த குறள்கள்: ${filteredKurals.length} / ${data.items.length}`;

    if (filteredKurals.length === 0) {
      el.kuralsContainer.replaceChildren();
      el.statusBanner.textContent = "தேடிய சொல்லுக்குப் பொருத்தமான குறள் கிடைக்கவில்லை.";
      el.statusBanner.classList.remove("error");
      el.statusBanner.hidden = false;
      el.paginationBar.hidden = true;
      return;
    }

    el.statusBanner.hidden = true;
    const start = (currentPage - 1) * PAGE_SIZE;
    const pageItems = filteredKurals.slice(start, start + PAGE_SIZE);

    const frag = document.createDocumentFragment();
    for (const kural of pageItems) {
      frag.appendChild(createKuralCard(kural));
    }
    el.kuralsContainer.replaceChildren(frag);

    el.paginationBar.hidden = totalPages <= 1;
    el.pageIndicator.textContent = `பக்கம் ${currentPage} / ${totalPages}`;
    el.prevPageBtn.disabled = currentPage <= 1;
    el.nextPageBtn.disabled = currentPage >= totalPages;
  }

  function openDialog(kuralNumber, colId = activeCollection, updateHash = true) {
    const data = store[colId];
    if (!data || !data.loaded) return;
    const kural = data.byNumber.get(Number(kuralNumber));
    if (!kural) return;

    if (colId !== activeCollection) {
      switchCollection(colId, false);
    }

    openKuralNumber = kural.kuralNumber;
    const secTitle = data.sectionMap.get(kural.sectionId) || kural.paalName || "";

    el.dialogCollectionBadge.textContent = COLLECTIONS[colId].title;
    el.dialogTitle.textContent = `குறள் எண்: ${kural.kuralNumber}`;
    el.dialogChapter.textContent = `${secTitle} • அதிகாரம்: ${kural.chapterName}`;
    el.dialogLine1.textContent = kural.line1;
    el.dialogLine2.textContent = kural.line2;

    if (kural.originalAuthor) {
      el.dialogAuthorLine.textContent = `மூல ஆசிரியர்: ${kural.originalAuthor}`;
      el.dialogAuthorLine.hidden = false;
    } else {
      el.dialogAuthorLine.textContent = "";
      el.dialogAuthorLine.hidden = true;
    }

    el.dialogMeaning.textContent = kural.meaning || "பொருள் மூலத் தரவில் இடம்பெறவில்லை.";

    el.dialogExplanationBlock.hidden = !(kural.explanation && kural.explanation.trim());
    el.dialogExplanation.textContent = kural.explanation || "";

    el.dialogExampleBlock.hidden = !(kural.realLifeExample && kural.realLifeExample.trim());
    el.dialogExample.textContent = kural.realLifeExample || "";

    el.dialogLessonBlock.hidden = !(kural.lifeLesson && kural.lifeLesson.trim());
    el.dialogLesson.textContent = kural.lifeLesson || "";

    el.dialogAttribution.textContent = colId === "thiruvalluvar"
      ? `திட்டத் தொகுப்பு: ${kural.creatorAttribution || "சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா"}`
      : (kural.creatorAttribution || "சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா");

    el.dialogPrevBtn.disabled = !data.byNumber.has(kural.kuralNumber - 1);
    el.dialogNextBtn.disabled = !data.byNumber.has(kural.kuralNumber + 1);

    el.dialogPrevBtn.onclick = () => openDialog(kural.kuralNumber - 1, colId);
    el.dialogNextBtn.onclick = () => openDialog(kural.kuralNumber + 1, colId);
    el.dialogCopyBtn.onclick = () => copyText(buildShareText(kural, colId), "திருக்குறள் நகலெடுக்கப்பட்டது.");
    el.dialogShareBtn.onclick = () => shareKuralLink(kural, colId);

    if (updateHash) {
      const url = new URL(window.location.href);
      url.searchParams.set("col", colId);
      url.hash = `${COLLECTIONS[colId].hashPrefix}-${kural.kuralNumber}`;
      history.replaceState(null, "", url.pathname + url.search + url.hash);
    }

    if (!el.dialog.open) {
      el.dialog.showModal();
    }
  }

  function handleHashOpen() {
    const hash = window.location.hash || "";
    const match = /^#(orig|tv|kural)-(\d+)$/.exec(hash);
    if (!match) return;
    const prefix = match[1];
    const n = Number(match[2]);
    const targetCol = prefix === "tv" ? "thiruvalluvar" : "original";
    if (store[targetCol].byNumber.has(n)) {
      openDialog(n, targetCol, false);
    }
  }

  function wireEvents() {
    el.tabOriginal.addEventListener("click", () => switchCollection("original"));
    el.tabThiruvalluvar.addEventListener("click", () => switchCollection("thiruvalluvar"));

    el.searchInput.addEventListener("input", (e) => {
      searchQuery = e.target.value;
      currentPage = 1;
      applyFilters();
    });

    el.clearSearchBtn.addEventListener("click", () => {
      el.searchInput.value = "";
      searchQuery = "";
      currentPage = 1;
      applyFilters();
      el.searchInput.focus();
    });

    el.jumpForm.addEventListener("submit", (e) => {
      e.preventDefault();
      const num = Number(el.jumpInput.value);
      if (Number.isInteger(num) && getActiveData().byNumber.has(num)) {
        openDialog(num, activeCollection);
        el.jumpInput.value = "";
      } else {
        showToast("1 முதல் 1330 வரையிலான சரியான குறள் எண்ணை உள்ளிடவும்.");
      }
    });

    el.chapterSelect.addEventListener("change", (e) => {
      activeChapter = e.target.value;
      currentPage = 1;
      applyFilters();
    });

    el.prevPageBtn.addEventListener("click", () => {
      if (currentPage > 1) {
        currentPage -= 1;
        applyFilters();
        el.kuralsContainer.scrollIntoView({ behavior: "smooth", block: "start" });
      }
    });

    el.nextPageBtn.addEventListener("click", () => {
      const totalPages = Math.max(1, Math.ceil(filteredKurals.length / PAGE_SIZE));
      if (currentPage < totalPages) {
        currentPage += 1;
        applyFilters();
        el.kuralsContainer.scrollIntoView({ behavior: "smooth", block: "start" });
      }
    });

    el.randomBtn.addEventListener("click", () => {
      const data = getActiveData();
      if (data.items.length > 0) {
        const pick = data.items[Math.floor(Math.random() * data.items.length)];
        openDialog(pick.kuralNumber, activeCollection);
      }
    });

    el.dialogCloseBtn.addEventListener("click", () => el.dialog.close());
    el.dialog.addEventListener("click", (e) => {
      if (e.target === el.dialog) el.dialog.close();
    });
    el.dialog.addEventListener("close", () => {
      openKuralNumber = null;
      if (/^#(orig|tv|kural)-\d+$/.test(window.location.hash)) {
        history.replaceState(null, "", window.location.pathname + window.location.search);
      }
    });

    document.addEventListener("keydown", (e) => {
      if (!el.dialog.open || openKuralNumber === null) return;
      const data = getActiveData();
      if (e.key === "ArrowLeft" && data.byNumber.has(openKuralNumber - 1)) {
        openDialog(openKuralNumber - 1, activeCollection);
      } else if (e.key === "ArrowRight" && data.byNumber.has(openKuralNumber + 1)) {
        openDialog(openKuralNumber + 1, activeCollection);
      }
    });

    if (el.copySiteUrlBtn) {
      el.copySiteUrlBtn.addEventListener("click", () => {
        copyText(OFFICIAL_SITE_URL, "இணையதள முகவரி நகலெடுக்கப்பட்டது.");
      });
    }

    const copyShaBtn = document.getElementById("copy-apk-sha256-btn");
    if (copyShaBtn) {
      copyShaBtn.addEventListener("click", () => {
        copyText(APK_RELEASE.sha256, "APK SHA-256 சரிபார்ப்புக் குறியீடு நகலெடுக்கப்பட்டது.");
      });
    }

    const apkBtn = document.getElementById("apk-download-btn");
    const apkStatus = document.getElementById("apk-download-status");
    if (apkBtn && APK_RELEASE.downloadUrl && /^https:\/\//i.test(APK_RELEASE.downloadUrl)) {
      apkBtn.href = APK_RELEASE.downloadUrl;
      apkBtn.setAttribute("download", APK_RELEASE.fileName);
      apkBtn.removeAttribute("aria-disabled");
      apkBtn.classList.remove("is-pending");
      apkBtn.textContent = `Download APK (${APK_RELEASE.sizeLabel})`;
      if (apkStatus) {
        apkStatus.hidden = true;
      }
    }

    window.addEventListener("hashchange", handleHashOpen);
  }

  async function loadCollection(colId) {
    const meta = COLLECTIONS[colId];
    const response = await fetch(meta.datasetUrl, { cache: "no-cache" });
    if (!response.ok) {
      throw new Error(`HTTP ${response.status} (${meta.datasetUrl})`);
    }
    const raw = await response.json();
    if (!Array.isArray(raw) || raw.length === 0) {
      throw new Error(`Empty dataset: ${meta.datasetUrl}`);
    }
    const sorted = raw.slice().sort((a, b) => Number(a.kuralNumber) - Number(b.kuralNumber));
    const entry = store[colId];
    entry.items = sorted;
    entry.byNumber = new Map(sorted.map((k) => [Number(k.kuralNumber), k]));
    entry.chapterCount = new Set(sorted.map((k) => getChapterKey(k))).size;
    entry.loaded = true;
    entry.error = null;
  }

  function resolveInitialCollection() {
    const hash = window.location.hash || "";
    if (hash.startsWith("#tv-")) return "thiruvalluvar";
    if (hash.startsWith("#orig-") || hash.startsWith("#kural-")) return "original";
    try {
      const colParam = new URLSearchParams(window.location.search).get("col");
      if (colParam === "thiruvalluvar" || colParam === "original") return colParam;
    } catch {
      // Ignore URLSearchParams edge cases
    }
    return "original";
  }

  async function init() {
    activeCollection = resolveInitialCollection();
    updateCollectionTabsUI();
    wireEvents();

    const results = await Promise.allSettled([
      loadCollection("original"),
      loadCollection("thiruvalluvar")
    ]);

    if (results[0].status === "rejected") {
      store.original.error = results[0].reason;
      console.error("Failed to load original Kaadhal Thirukkural dataset:", results[0].reason);
    }
    if (results[1].status === "rejected") {
      store.thiruvalluvar.error = results[1].reason;
      console.error("Failed to load Thiruvalluvar Thirukkural dataset:", results[1].reason);
    }

    updateGlobalStats();

    // If initial collection failed but the other loaded, fall back gracefully with toast
    if (store[activeCollection].error) {
      const fallback = activeCollection === "original" ? "thiruvalluvar" : "original";
      if (store[fallback].loaded) {
        switchCollection(fallback, false);
        showToast("ஒரு தொகுப்பு ஏற்றப்படவில்லை; கிடைத்த தொகுப்பு காட்டப்படுகிறது.");
      } else {
        switchCollection(activeCollection, false);
      }
      return;
    }

    switchCollection(activeCollection, false);
    handleHashOpen();
  }

  init();
})();
