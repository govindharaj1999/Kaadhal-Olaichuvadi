(() => {
  "use strict";

  const PAGE_SIZE = 24;
  const OFFICIAL_SITE_URL = "https://late-wave-f37b.govindharaj716.workers.dev";
  const SITE_SHARE_TEXT = "காதல் திருக்குறள் — 1,330 அசல் தமிழ் குறள்களை உள்நுழைவு இன்றி இணையத்தில் படிக்கலாம்.\nபடைப்பாளர்: கோவிந்தராஜ் – தர்மபுரி, தமிழ்நாடு.";
  const SECTION_META = [
    {
      id: "all",
      title: "அனைத்தும்",
      subtitle: "அனைத்து 10 பிரிவுகளிலும் உள்ள 1,330 அசல் காதல் திருக்குறள்கள்"
    },
    {
      id: "orig_kaadhal",
      title: "காதல்",
      subtitle: "பார்வையும் சிரிப்பும் இதயத்தில் விதைக்கும் இனிய நேசம் (133 குறள்கள்)"
    },
    {
      id: "orig_kaadhal_tholvi",
      title: "காதல் தோல்வி",
      subtitle: "சிதைந்த கனவுகளிலும் மனம் கற்றுக்கொள்ளும் வலிமை (133 குறள்கள்)"
    },
    {
      id: "orig_pirivu",
      title: "பிரிவு",
      subtitle: "தூரம் பிரித்தாலும் நெஞ்சில் மாறாத நெருக்கம் (133 குறள்கள்)"
    },
    {
      id: "orig_yekkam",
      title: "ஏக்கம்",
      subtitle: "காணத் துடிக்கும் விழிகளின் ஆழமான தவிப்பு (133 குறள்கள்)"
    },
    {
      id: "orig_ninaivugal",
      title: "நினைவுகள்",
      subtitle: "காலம் அழிக்க முடியாத இனிமைத் தடயங்கள் (133 குறள்கள்)"
    },
    {
      id: "orig_unarvugal",
      title: "உணர்வுகள்",
      subtitle: "வார்த்தைகள் சொல்லத் தயங்கும் மென்மையான இதய அதிர்வு (133 குறள்கள்)"
    },
    {
      id: "orig_manavunarvu",
      title: "மன உணர்ச்சி",
      subtitle: "மகிழ்ச்சி, சினம், கண்ணீர் மற்றும் மன அமைதியின் ஆழம் (133 குறள்கள்)"
    },
    {
      id: "orig_paasam",
      title: "பாசம்",
      subtitle: "எதிர்பார்ப்பின்றி அரவணைக்கும் தூய அன்பின் கரம் (133 குறள்கள்)"
    },
    {
      id: "orig_uravugal",
      title: "உறவுகள்",
      subtitle: "மன்னிப்பும் புரிதலும் வளர்க்கும் நீடித்த பிணைப்பு (133 குறள்கள்)"
    },
    {
      id: "orig_vaazhkkai",
      title: "வாழ்க்கை",
      subtitle: "வலிகளையும் அனுபவங்களையும் ஒளியாக மாற்றும் பயணம் (133 குறள்கள்)"
    }
  ];

  const sectionTitleMap = new Map(SECTION_META.map((s) => [s.id, s.title]));

  let allKurals = [];
  let filteredKurals = [];
  let byNumber = new Map();
  let activeSection = "all";
  let activeChapter = "";
  let searchQuery = "";
  let currentPage = 1;
  let openKuralNumber = null;
  let toastTimer = null;

  // DOM References
  const el = {
    statTotal: document.getElementById("stat-total"),
    statChapters: document.getElementById("stat-chapters"),
    dailySection: document.getElementById("daily-section"),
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
    dialog: document.getElementById("kural-dialog"),
    dialogCloseBtn: document.getElementById("dialog-close-btn"),
    dialogTitle: document.getElementById("dialog-title"),
    dialogChapter: document.getElementById("dialog-chapter"),
    dialogLine1: document.getElementById("dialog-line1"),
    dialogLine2: document.getElementById("dialog-line2"),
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
    qrDownloadBtn: document.getElementById("qr-download-btn"),
    qrShareBtn: document.getElementById("qr-share-site-btn"),
    qrCopyUrlBtn: document.getElementById("qr-copy-url-btn"),
    qrPrintBtn: document.getElementById("qr-print-btn"),
    toast: document.getElementById("toast")
  };

  function showToast(message) {
    el.toast.textContent = message;
    el.toast.hidden = false;
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(() => {
      el.toast.hidden = true;
    }, 2600);
  }

  function buildShareText(kural) {
    const secTitle = sectionTitleMap.get(kural.sectionId) || "";
    const parts = [
      "காதல் திருக்குறள்",
      kural.creatorAttribution || "சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா",
      `குறள் எண்: ${kural.kuralNumber}${secTitle ? " • " + secTitle : ""}`,
      `அதிகாரம்: ${kural.chapterName}`,
      "",
      kural.line1,
      kural.line2,
      "",
      `பொருள்: ${kural.meaning}`
    ];
    return parts.join("\n");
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

  function shareKuralLink(kural) {
    const url = new URL(window.location.href);
    url.hash = `kural-${kural.kuralNumber}`;
    const text = buildShareText(kural);
    if (navigator.share) {
      navigator.share({
        title: `காதல் திருக்குறள் #${kural.kuralNumber}`,
        text,
        url: url.toString()
      }).catch(() => {});
    } else {
      copyText(`${text}\n\n${url.toString()}`, "குறள் மற்றும் இணைப்பு நகலெடுக்கப்பட்டது.");
    }
  }

  function shareOfficialWebsite() {
    if (navigator.share) {
      navigator.share({
        title: "காதல் திருக்குறள் – பொது டிஜிட்டல் பதிப்பு",
        text: SITE_SHARE_TEXT,
        url: OFFICIAL_SITE_URL
      }).catch((err) => {
        if (err && err.name === "AbortError") return;
        copyText(`${SITE_SHARE_TEXT}\n\n${OFFICIAL_SITE_URL}`, "இணையதள விவரம் மற்றும் முகவரி நகலெடுக்கப்பட்டது.");
      });
    } else {
      copyText(`${SITE_SHARE_TEXT}\n\n${OFFICIAL_SITE_URL}`, "இணையதள விவரம் மற்றும் முகவரி நகலெடுக்கப்பட்டது.");
    }
  }

  function printQrPoster() {
    document.body.classList.add("print-qr-only");
    const cleanup = () => {
      document.body.classList.remove("print-qr-only");
      window.removeEventListener("afterprint", cleanup);
    };
    window.addEventListener("afterprint", cleanup);
    window.print();
  }

  function renderSectionPills() {
    const frag = document.createDocumentFragment();
    for (const sec of SECTION_META) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.role = "tab";
      btn.className = "section-pill" + (activeSection === sec.id ? " active" : "");
      btn.setAttribute("aria-selected", String(activeSection === sec.id));
      btn.textContent = sec.id === "all" ? `${sec.title} (${allKurals.length})` : sec.title;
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
    const current = SECTION_META.find((s) => s.id === activeSection) || SECTION_META[0];
    el.activeSectionSubtitle.textContent = current.subtitle;
  }

  function populateChapterSelect() {
    const source = activeSection === "all"
      ? allKurals
      : allKurals.filter((k) => k.sectionId === activeSection);

    const chaptersMap = new Map();
    for (const k of source) {
      const key = `${k.sectionId}|${k.chapterName}`;
      if (!chaptersMap.has(key)) {
        chaptersMap.set(key, {
          key,
          label: activeSection === "all"
            ? `${sectionTitleMap.get(k.sectionId) || ""} — ${k.chapterName}`
            : k.chapterName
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
    if (allKurals.length === 0) return;
    const now = new Date();
    const dayKey = Math.floor(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()) / 86400000);
    const kural = allKurals[Math.abs(dayKey) % allKurals.length];
    const secTitle = sectionTitleMap.get(kural.sectionId) || "";

    el.dailyNumberBadge.textContent = `குறள் எண்: ${kural.kuralNumber}`;
    el.dailySectionChapter.textContent = `${secTitle} • அதிகாரம்: ${kural.chapterName}`;
    el.dailyLine1.textContent = kural.line1;
    el.dailyLine2.textContent = kural.line2;
    el.dailyMeaning.textContent = kural.meaning;
    el.dailyReadBtn.onclick = () => openDialog(kural.kuralNumber);
    el.dailyCopyBtn.onclick = () => copyText(buildShareText(kural), "திருக்குறள் நகலெடுக்கப்பட்டது.");
    el.dailySection.hidden = false;
  }

  function applyFilters() {
    const q = searchQuery.trim().toLowerCase();
    const isDigits = /^\d+$/.test(q);
    const targetNum = isDigits ? Number(q) : null;

    filteredKurals = allKurals.filter((k) => {
      if (activeSection !== "all" && k.sectionId !== activeSection) return false;
      if (activeChapter && `${k.sectionId}|${k.chapterName}` !== activeChapter) return false;
      if (!q) return true;
      if (isDigits) {
        return k.kuralNumber === targetNum || String(k.kuralNumber).includes(q);
      }
      const haystack = [
        k.line1,
        k.line2,
        k.meaning,
        k.chapterName,
        k.explanation || "",
        k.realLifeExample || "",
        k.lifeLesson || "",
        sectionTitleMap.get(k.sectionId) || ""
      ].join(" ").toLowerCase();
      return haystack.includes(q);
    });

    el.clearSearchBtn.hidden = q.length === 0;
    const totalPages = Math.max(1, Math.ceil(filteredKurals.length / PAGE_SIZE));
    if (currentPage > totalPages) currentPage = totalPages;
    renderCurrentPage(totalPages);
  }

  function createKuralCard(kural) {
    const secTitle = sectionTitleMap.get(kural.sectionId) || "";
    const card = document.createElement("article");
    card.className = "kural-card";
    card.id = `card-kural-${kural.kuralNumber}`;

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
    meaning.textContent = kural.meaning;

    const actions = document.createElement("div");
    actions.className = "card-actions";

    const readBtn = document.createElement("button");
    readBtn.type = "button";
    readBtn.className = "btn-primary";
    readBtn.textContent = "முழு விளக்கம்";
    readBtn.addEventListener("click", () => openDialog(kural.kuralNumber));

    const copyBtn = document.createElement("button");
    copyBtn.type = "button";
    copyBtn.className = "btn-outline";
    copyBtn.textContent = "நகலெடு";
    copyBtn.addEventListener("click", () => copyText(buildShareText(kural), "திருக்குறள் நகலெடுக்கப்பட்டது."));

    actions.append(readBtn, copyBtn);
    card.append(top, couplet, meaning, actions);
    return card;
  }

  function renderCurrentPage(totalPages) {
    el.resultSummary.textContent = `கிடைத்த குறள்கள்: ${filteredKurals.length} / ${allKurals.length}`;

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

  function openDialog(kuralNumber, updateHash = true) {
    const kural = byNumber.get(Number(kuralNumber));
    if (!kural) return;
    openKuralNumber = kural.kuralNumber;
    const secTitle = sectionTitleMap.get(kural.sectionId) || "";

    el.dialogTitle.textContent = `குறள் எண்: ${kural.kuralNumber}`;
    el.dialogChapter.textContent = `${secTitle} • அதிகாரம்: ${kural.chapterName}`;
    el.dialogLine1.textContent = kural.line1;
    el.dialogLine2.textContent = kural.line2;
    el.dialogMeaning.textContent = kural.meaning || "";

    el.dialogExplanationBlock.hidden = !kural.explanation;
    el.dialogExplanation.textContent = kural.explanation || "";

    el.dialogExampleBlock.hidden = !kural.realLifeExample;
    el.dialogExample.textContent = kural.realLifeExample || "";

    el.dialogLessonBlock.hidden = !kural.lifeLesson;
    el.dialogLesson.textContent = kural.lifeLesson || "";

    el.dialogAttribution.textContent =
      kural.creatorAttribution || "சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா";

    el.dialogPrevBtn.disabled = !byNumber.has(kural.kuralNumber - 1);
    el.dialogNextBtn.disabled = !byNumber.has(kural.kuralNumber + 1);

    el.dialogPrevBtn.onclick = () => openDialog(kural.kuralNumber - 1);
    el.dialogNextBtn.onclick = () => openDialog(kural.kuralNumber + 1);
    el.dialogCopyBtn.onclick = () => copyText(buildShareText(kural), "திருக்குறள் நகலெடுக்கப்பட்டது.");
    el.dialogShareBtn.onclick = () => shareKuralLink(kural);

    if (updateHash) {
      history.replaceState(null, "", `#kural-${kural.kuralNumber}`);
    }

    if (!el.dialog.open) {
      el.dialog.showModal();
    }
  }

  function handleHashOpen() {
    const match = /^#kural-(\d+)$/.exec(window.location.hash || "");
    if (match) {
      const n = Number(match[1]);
      if (byNumber.has(n)) {
        openDialog(n, false);
      }
    }
  }

  function wireEvents() {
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
      if (Number.isInteger(num) && byNumber.has(num)) {
        openDialog(num);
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
      if (allKurals.length > 0) {
        const pick = allKurals[Math.floor(Math.random() * allKurals.length)];
        openDialog(pick.kuralNumber);
      }
    });

    el.dialogCloseBtn.addEventListener("click", () => el.dialog.close());
    el.dialog.addEventListener("click", (e) => {
      if (e.target === el.dialog) el.dialog.close();
    });
    el.dialog.addEventListener("close", () => {
      openKuralNumber = null;
      if (/^#kural-\d+$/.test(window.location.hash)) {
        history.replaceState(null, "", window.location.pathname + window.location.search);
      }
    });

    document.addEventListener("keydown", (e) => {
      if (!el.dialog.open || openKuralNumber === null) return;
      if (e.key === "ArrowLeft" && byNumber.has(openKuralNumber - 1)) {
        openDialog(openKuralNumber - 1);
      } else if (e.key === "ArrowRight" && byNumber.has(openKuralNumber + 1)) {
        openDialog(openKuralNumber + 1);
      }
    });

    if (el.qrDownloadBtn) {
      el.qrDownloadBtn.addEventListener("click", () => {
        showToast("QR Code பதிவிறக்கம் தொடங்கப்பட்டது.");
      });
    }

    if (el.qrShareBtn) {
      el.qrShareBtn.addEventListener("click", shareOfficialWebsite);
    }

    if (el.qrCopyUrlBtn) {
      el.qrCopyUrlBtn.addEventListener("click", () => {
        copyText(OFFICIAL_SITE_URL, "இணையதள முகவரி நகலெடுக்கப்பட்டது.");
      });
    }

    if (el.qrPrintBtn) {
      el.qrPrintBtn.addEventListener("click", printQrPoster);
    }

    window.addEventListener("hashchange", handleHashOpen);
  }

  async function init() {
    wireEvents();
    try {
      const response = await fetch("data/original_kaadhal_1330.json", { cache: "no-cache" });
      if (!response.ok) {
        throw new Error(`HTTP ${response.status}`);
      }
      const data = await response.json();
      if (!Array.isArray(data) || data.length === 0) {
        throw new Error("Empty dataset");
      }

      allKurals = data.slice().sort((a, b) => Number(a.kuralNumber) - Number(b.kuralNumber));
      byNumber = new Map(allKurals.map((k) => [Number(k.kuralNumber), k]));

      const uniqueChapters = new Set(allKurals.map((k) => `${k.sectionId}|${k.chapterName}`));
      el.statTotal.textContent = allKurals.length.toLocaleString("en-US");
      el.statChapters.textContent = uniqueChapters.size.toLocaleString("en-US");

      renderSectionPills();
      populateChapterSelect();
      renderDailySpotlight();
      applyFilters();
      handleHashOpen();
    } catch (err) {
      el.statusBanner.classList.add("error");
      el.statusBanner.textContent =
        "குறள் தரவுக்கோப்பை (data/original_kaadhal_1330.json) ஏற்ற முடியவில்லை. தயவுசெய்து HTTPS இணையதளம் அல்லது உள்ளூர் HTTP சேவையகம் வழியாகத் திறக்கவும்.";
      el.resultSummary.textContent = "தரவு ஏற்றல் தோல்வி";
      console.error("Failed to load Kaadhal Thirukkural dataset:", err);
    }
  }

  init();
})();
