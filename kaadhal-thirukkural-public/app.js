(() => {
  "use strict";

  const PAGE_SIZE = 24;
  const OFFICIAL_SITE_URL = "https://sparkling-math-40e5.govindharaj716.workers.dev/";
  const APK_RELEASE = {
    fileName: "Kaadhal-Thirukkural-Final-Debug.apk",
    versionName: "1.0",
    versionCode: 1,
    sizeLabel: "36.99 MB (35.28 MiB)",
    sha256: "8bd5481f942ef84863d375cb5a2a489e3390f642cbb501e0cb2f9f20cb23a07c",
    // Verified HTTPS GitHub Releases URL for the live Download APK button.
    downloadUrl: "https://github.com/govindharaj1999/Kaadhal-Olaichuvadi/releases/download/v1.0.0/Kaadhal-Olaichuvadi-Latest.apk"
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
    dailyShareBtn: document.getElementById("daily-share-btn"),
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
    dialogDownloadImgBtn: document.getElementById("dialog-download-img-btn"),
    dialogInstagramBtn: document.getElementById("dialog-instagram-btn"),
    dialogWhatsappBtn: document.getElementById("dialog-whatsapp-btn"),
    dialogFacebookBtn: document.getElementById("dialog-facebook-btn"),
    dialogXBtn: document.getElementById("dialog-x-btn"),
    toast: document.getElementById("toast")
  };

  const SOCIAL_ICON_PATHS = {
    instagram: "M7.8 2h8.4C19.4 2 22 4.6 22 7.8v8.4a5.8 5.8 0 0 1-5.8 5.8H7.8C4.6 22 2 19.4 2 16.2V7.8A5.8 5.8 0 0 1 7.8 2m-.2 2A3.6 3.6 0 0 0 4 7.6v8.8C4 18.39 5.61 20 7.6 20h8.8a3.6 3.6 0 0 0 3.6-3.6V7.6C20 5.61 18.39 4 16.4 4H7.6m9.65 1.5a1.25 1.25 0 0 1 1.25 1.25A1.25 1.25 0 0 1 17.25 8 1.25 1.25 0 0 1 16 6.75a1.25 1.25 0 0 1 1.25-1.25M12 7a5 5 0 0 1 5 5 5 5 0 0 1-5 5 5 5 0 0 1-5-5 5 5 0 0 1 5-5m0 2a3 3 0 0 0-3 3 3 3 0 0 0 3 3 3 3 0 0 0 3-3 3 3 0 0 0-3-3Z",
    whatsapp: "M12.04 2c-5.46 0-9.91 4.45-9.91 9.91 0 1.75.46 3.45 1.32 4.95L2.05 22l5.25-1.38c1.45.79 3.08 1.21 4.74 1.21 5.46 0 9.91-4.45 9.91-9.91 0-2.65-1.03-5.14-2.9-7.01A9.816 9.816 0 0 0 12.04 2m.01 1.67c2.2 0 4.26.86 5.82 2.42a8.225 8.225 0 0 1 2.41 5.83c0 4.54-3.7 8.23-8.24 8.23-1.48 0-2.93-.39-4.19-1.15l-.3-.17-3.12.82.83-3.04-.2-.32a8.188 8.188 0 0 1-1.26-4.38c.01-4.54 3.7-8.24 8.25-8.24M8.53 7.33c-.16 0-.43.06-.66.31-.22.25-.87.85-.87 2.07s.89 2.4 1.01 2.56c.13.17 1.76 2.68 4.26 3.76.59.26 1.06.41 1.42.52.6.19 1.14.16 1.57.1.48-.07 1.47-.6 1.68-1.18.2-.58.2-1.08.14-1.18-.06-.11-.22-.17-.47-.29-.25-.12-1.47-.73-1.7-.81-.23-.08-.39-.12-.56.13-.17.25-.64.81-.79.97-.14.17-.29.19-.54.06-.25-.12-1.05-.39-2-1.23-.74-.66-1.24-1.47-1.38-1.72-.15-.25-.02-.38.11-.5.11-.11.25-.29.37-.43.13-.15.17-.25.25-.42.08-.16.04-.31-.02-.43-.06-.13-.56-1.35-.77-1.85-.2-.48-.41-.42-.56-.42-.14 0-.31-.02-.47-.02Z",
    facebook: "M22 12c0-5.52-4.48-10-10-10S2 6.48 2 12c0 4.84 3.44 8.87 8 9.8V15H8v-3h2V9.5C10 7.57 11.57 6 13.5 6H16v3h-2c-.55 0-1 .45-1 1v2h3v3h-3v6.95c5.05-.5 9-4.76 9-9.95Z",
    x: "M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231 5.451-6.231Zm-1.161 17.52h1.833L7.084 4.126H5.117l11.966 15.644Z",
    share: "M18 16.08c-.76 0-1.44.3-1.96.77L8.91 12.7c.05-.23.09-.46.09-.7s-.04-.47-.09-.7l7.05-4.11c.54.5 1.25.81 2.04.81 1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3c0 .24.04.47.09.7L8.04 9.81C7.5 9.31 6.79 9 6 9c-1.66 0-3 1.34-3 3s1.34 3 3 3c.79 0 1.5-.31 2.04-.81l7.12 4.16c-.05.21-.08.43-.08.65 0 1.61 1.31 2.92 2.92 2.92s2.92-1.31 2.92-2.92-1.31-2.92-2.92-2.92Z"
  };

  const OFFICIAL_CREATOR_LINES = [
    "சு. கோவிந்தராஜன் (Govindharaj)",
    "தர்மபுரி, தமிழ்நாடு, இந்தியா"
  ];
  const SHARE_IMG_WIDTH = 1080;
  const SHARE_IMG_HEIGHT = 1350;
  const portraitCache = new Map();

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

  function getKuralShareUrl(kural, colId = activeCollection) {
    const meta = COLLECTIONS[colId] || COLLECTIONS.original;
    let baseUrl = OFFICIAL_SITE_URL;
    try {
      const current = new URL(window.location.href);
      if (current.protocol === "https:") {
        baseUrl = `${current.origin}${current.pathname}`;
      }
    } catch {
      // Keep canonical OFFICIAL_SITE_URL
    }
    const url = new URL(baseUrl);
    url.searchParams.set("col", colId);
    url.hash = `${meta.hashPrefix}-${kural.kuralNumber}`;
    return url.toString();
  }

  function buildShortXText(kural, colId = activeCollection) {
    const meta = COLLECTIONS[colId];
    const header = `காதல் திருக்குறள் (${meta.shortTitle} #${kural.kuralNumber})`;
    const couplet = `${kural.line1}\n${kural.line2}`;
    const body = `${header}\n\n${couplet}`;
    return body.length > 220 ? body.slice(0, 217).trimEnd() + "…" : body;
  }

  function buildWhatsAppShareUrl(kural, colId = activeCollection) {
    const shareUrl = getKuralShareUrl(kural, colId);
    const fullText = `${buildShareText(kural, colId)}\n\n${shareUrl}`;
    return `https://wa.me/?text=${encodeURIComponent(fullText)}`;
  }

  function buildFacebookShareUrl(kural, colId = activeCollection) {
    const shareUrl = getKuralShareUrl(kural, colId);
    const quote = buildShareText(kural, colId);
    return `https://www.facebook.com/sharer/sharer.php?u=${encodeURIComponent(shareUrl)}&quote=${encodeURIComponent(quote)}`;
  }

  function buildXShareUrl(kural, colId = activeCollection) {
    const shareUrl = getKuralShareUrl(kural, colId);
    const text = buildShortXText(kural, colId);
    return `https://twitter.com/intent/tweet?text=${encodeURIComponent(text)}&url=${encodeURIComponent(shareUrl)}`;
  }

  function openExternalShare(targetUrl) {
    try {
      const opened = window.open(targetUrl, "_blank", "noopener,noreferrer");
      if (!opened) {
        copyText(targetUrl, "பகிர்வு இணைப்பு நகலெடுக்கப்பட்டது.");
      }
    } catch {
      copyText(targetUrl, "பகிர்வு இணைப்பு நகலெடுக்கப்பட்டது.");
    }
  }

  function createSocialIconSvg(platform) {
    const svgNS = "http://www.w3.org/2000/svg";
    const svg = document.createElementNS(svgNS, "svg");
    svg.setAttribute("class", "social-icon");
    svg.setAttribute("viewBox", "0 0 24 24");
    svg.setAttribute("aria-hidden", "true");
    const path = document.createElementNS(svgNS, "path");
    path.setAttribute("fill", "currentColor");
    path.setAttribute("d", SOCIAL_ICON_PATHS[platform] || "");
    svg.appendChild(path);
    return svg;
  }

  function loadImageOptional(src) {
    if (portraitCache.has(src)) return portraitCache.get(src);
    const promise = new Promise((resolve) => {
      if (typeof Image !== "function") {
        resolve(null);
        return;
      }
      const img = new Image();
      img.crossOrigin = "anonymous";
      img.onload = () => resolve(img);
      img.onerror = () => resolve(null);
      img.src = src;
    });
    portraitCache.set(src, promise);
    return promise;
  }

  function wrapCanvasText(ctx, text, maxWidth) {
    const clean = String(text || "").trim();
    if (!clean) return [];
    const lines = [];
    for (const para of clean.split(/\r?\n/)) {
      const words = para.split(/\s+/).filter(Boolean);
      if (words.length === 0) continue;
      let current = words[0];
      for (let i = 1; i < words.length; i += 1) {
        const candidate = `${current} ${words[i]}`;
        if (ctx.measureText(candidate).width <= maxWidth) {
          current = candidate;
        } else {
          lines.push(current);
          current = words[i];
        }
      }
      lines.push(current);
    }
    return lines;
  }

  function drawRoundedRect(ctx, x, y, w, h, r) {
    const radius = Math.min(r, w / 2, h / 2);
    ctx.beginPath();
    ctx.moveTo(x + radius, y);
    ctx.lineTo(x + w - radius, y);
    ctx.quadraticCurveTo(x + w, y, x + w, y + radius);
    ctx.lineTo(x + w, y + h - radius);
    ctx.quadraticCurveTo(x + w, y + h, x + w - radius, y + h);
    ctx.lineTo(x + radius, y + h);
    ctx.quadraticCurveTo(x, y + h, x, y + h - radius);
    ctx.lineTo(x, y + radius);
    ctx.quadraticCurveTo(x, y, x + radius, y);
    ctx.closePath();
  }

  function getShareImageFileName(kural, colId = activeCollection) {
    const safeCol = colId === "thiruvalluvar" ? "thiruvalluvar" : "kaadhal";
    return `kaadhal-thirukkural-${safeCol}-${kural.kuralNumber}.png`;
  }

  async function generateKuralShareImageBlob(kural, colId = activeCollection) {
    const meta = COLLECTIONS[colId] || COLLECTIONS.original;
    const secTitle = (store[colId] && store[colId].sectionMap.get(kural.sectionId)) || kural.paalName || "";
    const isClassical = colId === "thiruvalluvar";
    const portraitSrc = isClassical ? "assets/thiruvalluvar-portrait.jpg" : "assets/project-portrait.png";

    if (document.fonts && document.fonts.ready) {
      try {
        await document.fonts.ready;
      } catch {
        // Proceed with available fonts
      }
    }

    const portraitImg = await loadImageOptional(portraitSrc);
    const canvas = document.createElement("canvas");
    canvas.width = SHARE_IMG_WIDTH;
    canvas.height = SHARE_IMG_HEIGHT;
    const ctx = canvas.getContext("2d");
    if (!ctx) {
      throw new Error("Canvas 2D context unavailable");
    }

    const W = SHARE_IMG_WIDTH;
    const H = SHARE_IMG_HEIGHT;

    // 1. Palm-leaf parchment gradient background
    const bgGrad = ctx.createLinearGradient(0, 0, 0, H);
    bgGrad.addColorStop(0, "#fcf5e3");
    bgGrad.addColorStop(0.5, "#f6ebd0");
    bgGrad.addColorStop(1, "#ebdab2");
    ctx.fillStyle = bgGrad;
    ctx.fillRect(0, 0, W, H);

    // Subtle horizontal palm-leaf fibers
    ctx.strokeStyle = "rgba(139, 107, 54, 0.08)";
    ctx.lineWidth = 1;
    for (let y = 24; y < H; y += 26) {
      ctx.beginPath();
      ctx.moveTo(0, y);
      ctx.lineTo(W, y);
      ctx.stroke();
    }

    // 2. Inner manuscript card surface + ornate double border
    ctx.save();
    drawRoundedRect(ctx, 48, 48, W - 96, H - 96, 36);
    ctx.fillStyle = "rgba(253, 248, 236, 0.96)";
    ctx.fill();
    ctx.strokeStyle = "#821e18";
    ctx.lineWidth = 6;
    ctx.stroke();
    ctx.restore();

    drawRoundedRect(ctx, 68, 68, W - 136, H - 136, 26);
    ctx.strokeStyle = "#9e6816";
    ctx.lineWidth = 2.5;
    ctx.stroke();

    // Decorative corner diamonds
    ctx.fillStyle = "#9e6816";
    for (const [cx, cy] of [[96, 96], [W - 96, 96], [96, H - 96], [W - 96, H - 96]]) {
      ctx.beginPath();
      ctx.moveTo(cx, cy - 10);
      ctx.lineTo(cx + 10, cy);
      ctx.lineTo(cx, cy + 10);
      ctx.lineTo(cx - 10, cy);
      ctx.closePath();
      ctx.fill();
    }

    // 3. Subtle circular author portrait watermark
    if (portraitImg) {
      ctx.save();
      ctx.globalAlpha = 0.08;
      ctx.beginPath();
      ctx.arc(W / 2, H * 0.52, 260, 0, Math.PI * 2);
      ctx.clip();
      ctx.drawImage(portraitImg, W / 2 - 260, H * 0.52 - 260, 520, 520);
      ctx.restore();
    }

    // 4. Header: Title + Collection Badge + Kural Number
    ctx.textAlign = "center";
    ctx.textBaseline = "middle";
    ctx.fillStyle = "#821e18";
    ctx.font = '700 44px "NotoSerifTamilLocal", "Noto Serif Tamil", Georgia, serif';
    ctx.fillText("காதல் திருக்குறள்", W / 2, 152);

    // Collection pill
    const colLabel = meta.title;
    ctx.font = '700 26px "NotoSansTamilLocal", "Noto Sans Tamil", sans-serif';
    const colWidth = Math.min(W - 220, ctx.measureText(colLabel).width + 64);
    drawRoundedRect(ctx, (W - colWidth) / 2, 196, colWidth, 52, 26);
    ctx.fillStyle = isClassical ? "#dee9d1" : "#f4d9d2";
    ctx.fill();
    ctx.strokeStyle = isClassical ? "rgba(58, 88, 40, 0.35)" : "rgba(130, 30, 24, 0.32)";
    ctx.lineWidth = 2;
    ctx.stroke();
    ctx.fillStyle = isClassical ? "#3a5828" : "#821e18";
    ctx.fillText(colLabel, W / 2, 223);

    // Number pill
    const numLabel = `குறள் எண்: ${kural.kuralNumber}`;
    ctx.font = '700 28px "NotoSansTamilLocal", "Noto Sans Tamil", sans-serif';
    const numW = ctx.measureText(numLabel).width + 64;
    drawRoundedRect(ctx, (W - numW) / 2, 272, numW, 54, 27);
    ctx.fillStyle = "#f4e4be";
    ctx.fill();
    ctx.fillStyle = "#6c4508";
    ctx.fillText(numLabel, W / 2, 300);

    // Section & chapter line
    const chapterMeta = secTitle ? `${secTitle}  •  அதிகாரம்: ${kural.chapterName}` : `அதிகாரம்: ${kural.chapterName}`;
    ctx.fillStyle = "#9e6816";
    ctx.font = '700 26px "NotoSansTamilLocal", "Noto Sans Tamil", sans-serif';
    const chapLines = wrapCanvasText(ctx, chapterMeta, W - 200).slice(0, 2);
    let yCursor = 362;
    for (const line of chapLines) {
      ctx.fillText(line, W / 2, yCursor);
      yCursor += 38;
    }

    // 5. Complete Tamil Kural (auto-fit font size)
    yCursor = Math.max(yCursor + 34, 452);
    const maxCoupletW = W - 180;
    let coupletFont = 40;
    let l1Lines = [];
    let l2Lines = [];
    while (coupletFont >= 26) {
      ctx.font = `700 ${coupletFont}px "NotoSerifTamilLocal", "Noto Serif Tamil", Georgia, serif`;
      l1Lines = wrapCanvasText(ctx, kural.line1, maxCoupletW);
      l2Lines = wrapCanvasText(ctx, kural.line2, maxCoupletW);
      if (l1Lines.length + l2Lines.length <= 4) break;
      coupletFont -= 2;
    }
    ctx.fillStyle = "#23150b";
    ctx.font = `700 ${coupletFont}px "NotoSerifTamilLocal", "Noto Serif Tamil", Georgia, serif`;
    for (const line of l1Lines) {
      ctx.fillText(line, W / 2, yCursor);
      yCursor += coupletFont * 1.5;
    }
    yCursor += 8;
    for (const line of l2Lines) {
      ctx.fillText(line, W / 2, yCursor);
      yCursor += coupletFont * 1.5;
    }

    if (kural.originalAuthor) {
      yCursor += 10;
      ctx.fillStyle = "#821e18";
      ctx.font = '700 24px "NotoSansTamilLocal", "Noto Sans Tamil", sans-serif';
      ctx.fillText(`மூல ஆசிரியர்: ${kural.originalAuthor}`, W / 2, yCursor);
      yCursor += 34;
    }

    // Decorative divider
    yCursor += 22;
    ctx.strokeStyle = "#9e6816";
    ctx.lineWidth = 2.5;
    ctx.beginPath();
    ctx.moveTo(W / 2 - 190, yCursor);
    ctx.lineTo(W / 2 + 190, yCursor);
    ctx.stroke();
    ctx.fillStyle = "#821e18";
    ctx.beginPath();
    ctx.arc(W / 2, yCursor, 6, 0, Math.PI * 2);
    ctx.fill();

    // 6. Tamil Meaning block (auto-fit to stay clear of footer)
    yCursor += 52;
    ctx.fillStyle = "#821e18";
    ctx.font = '700 30px "NotoSerifTamilLocal", "Noto Serif Tamil", Georgia, serif';
    ctx.fillText("பொருள்", W / 2, yCursor);
    yCursor += 46;

    const meaningText = kural.meaning || "பொருள் மூலத் தரவில் இடம்பெறவில்லை.";
    const maxMeaningW = W - 200;
    const footerTop = 1096;
    let meaningFont = 28;
    let meaningLines = [];
    while (meaningFont >= 20) {
      ctx.font = `500 ${meaningFont}px "NotoSansTamilLocal", "Noto Sans Tamil", sans-serif`;
      meaningLines = wrapCanvasText(ctx, meaningText, maxMeaningW);
      if (yCursor + meaningLines.length * (meaningFont * 1.55) <= footerTop - 20) break;
      meaningFont -= 2;
    }
    const maxMeaningLines = Math.max(2, Math.floor((footerTop - yCursor - 10) / (meaningFont * 1.55)));
    if (meaningLines.length > maxMeaningLines) {
      meaningLines = meaningLines.slice(0, maxMeaningLines);
      meaningLines[maxMeaningLines - 1] = `${meaningLines[maxMeaningLines - 1].replace(/…$/, "")}…`;
    }
    ctx.fillStyle = "#3f2e1f";
    ctx.font = `500 ${meaningFont}px "NotoSansTamilLocal", "Noto Sans Tamil", sans-serif`;
    for (const line of meaningLines) {
      ctx.fillText(line, W / 2, yCursor);
      yCursor += meaningFont * 1.55;
    }

    // 7. Footer attribution band
    drawRoundedRect(ctx, 96, footerTop, W - 192, 162, 22);
    ctx.fillStyle = "rgba(239, 227, 197, 0.88)";
    ctx.fill();
    ctx.strokeStyle = "rgba(158, 104, 22, 0.45)";
    ctx.lineWidth = 2;
    ctx.stroke();

    if (portraitImg) {
      ctx.save();
      ctx.beginPath();
      ctx.arc(178, footerTop + 81, 52, 0, Math.PI * 2);
      ctx.clip();
      ctx.drawImage(portraitImg, 126, footerTop + 29, 104, 104);
      ctx.restore();
      ctx.strokeStyle = "#821e18";
      ctx.lineWidth = 3;
      ctx.beginPath();
      ctx.arc(178, footerTop + 81, 52, 0, Math.PI * 2);
      ctx.stroke();
    }

    const attrX = portraitImg ? 256 : W / 2;
    ctx.textAlign = portraitImg ? "left" : "center";
    ctx.fillStyle = "#23150b";
    ctx.font = '700 26px "NotoSansTamilLocal", "Noto Sans Tamil", sans-serif';
    ctx.fillText(OFFICIAL_CREATOR_LINES[0], attrX, footerTop + 52);
    ctx.fillStyle = "#5d4632";
    ctx.font = '600 23px "NotoSansTamilLocal", "Noto Sans Tamil", sans-serif';
    ctx.fillText(OFFICIAL_CREATOR_LINES[1], attrX, footerTop + 92);
    ctx.fillStyle = "#821e18";
    ctx.font = '600 20px "NotoSansTamilLocal", "Noto Sans Tamil", sans-serif';
    ctx.fillText("sparkling-math-40e5.govindharaj716.workers.dev", attrX, footerTop + 130);

    // Export PNG Blob
    const blob = await new Promise((resolve) => {
      if (typeof canvas.toBlob === "function") {
        canvas.toBlob((b) => resolve(b), "image/png");
      } else {
        resolve(null);
      }
    });
    if (blob) return blob;

    // DataURL fallback
    const dataUrl = canvas.toDataURL("image/png");
    const bin = atob(dataUrl.split(",")[1]);
    const bytes = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i += 1) bytes[i] = bin.charCodeAt(i);
    return new Blob([bytes], { type: "image/png" });
  }

  function downloadBlob(blob, fileName) {
    const objectUrl = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = objectUrl;
    link.download = fileName;
    link.style.display = "none";
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    window.setTimeout(() => {
      try {
        URL.revokeObjectURL(objectUrl);
      } catch {
        // Ignore cleanup failure
      }
    }, 1500);
  }

  async function downloadKuralImage(kural, colId = activeCollection) {
    showToast("1080×1350 குறள் படம் உருவாக்கப்படுகிறது…");
    try {
      const blob = await generateKuralShareImageBlob(kural, colId);
      downloadBlob(blob, getShareImageFileName(kural, colId));
      showToast("குறள் படம் (1080×1350 PNG) பதிவிறக்கப்பட்டது.");
    } catch {
      showToast("படம் உருவாக்க முடியவில்லை. உரையை நகலெடுத்துப் பகிரவும்.");
    }
  }

  async function shareKuralForInstagram(kural, colId = activeCollection) {
    const fileName = getShareImageFileName(kural, colId);
    const shareUrl = getKuralShareUrl(kural, colId);
    const caption = `${buildShareText(kural, colId)}\n\n${shareUrl}`;
    showToast("Instagram பகிர்விற்கான 1080×1350 படம் தயாராகிறது…");
    let blob;
    try {
      blob = await generateKuralShareImageBlob(kural, colId);
    } catch {
      copyText(caption, "படம் உருவாக்க முடியவில்லை; குறள் உரை நகலெடுக்கப்பட்டது.");
      return;
    }

    let file = null;
    if (typeof File === "function") {
      try {
        file = new File([blob], fileName, { type: "image/png" });
      } catch {
        file = null;
      }
    }

    if (file && navigator.share && typeof navigator.canShare === "function") {
      let canShareFile = false;
      try {
        canShareFile = navigator.canShare({ files: [file] });
      } catch {
        canShareFile = false;
      }
      if (canShareFile) {
        try {
          await navigator.share({
            title: `${COLLECTIONS[colId].title} #${kural.kuralNumber}`,
            text: caption,
            files: [file]
          });
          return;
        } catch (err) {
          if (err && err.name === "AbortError") return;
          // Fall through to honest download fallback
        }
      }
    }

    downloadBlob(blob, fileName);
    copyText(
      caption,
      "படம் பதிவிறக்கப்பட்டது. Instagram-இல் நீங்களே தேர்வு செய்து பகிரவும்; உரையும் நகலெடுக்கப்பட்டது."
    );
  }

  function shareKuralLink(kural, colId = activeCollection) {
    const shareUrl = getKuralShareUrl(kural, colId);
    const text = buildShareText(kural, colId);
    if (navigator.share) {
      navigator.share({
        title: `${COLLECTIONS[colId].title} #${kural.kuralNumber}`,
        text,
        url: shareUrl
      }).catch((err) => {
        if (err && err.name === "AbortError") return;
        copyText(`${text}\n\n${shareUrl}`, "குறள் மற்றும் இணைப்பு நகலெடுக்கப்பட்டது.");
      });
    } else {
      copyText(`${text}\n\n${shareUrl}`, "குறள் மற்றும் இணைப்பு நகலெடுக்கப்பட்டது.");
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
      safeUpdateUrl((url) => {
        url.searchParams.set("col", colId);
        if (/^#(orig|tv|kural)-\d+$/.test(url.hash)) {
          url.hash = "";
        }
      });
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
    if (el.dailyShareBtn) {
      el.dailyShareBtn.onclick = () => shareKuralLink(kural, activeCollection);
    }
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
    card.setAttribute("role", "button");
    card.tabIndex = 0;
    card.setAttribute("aria-label", `குறள் ${kural.kuralNumber} — ${kural.chapterName} முழு விளக்கம் திறக்க`);

    const openThisKural = () => openDialog(kural.kuralNumber, activeCollection);
    card.addEventListener("click", (e) => {
      if (e.target && e.target.closest && e.target.closest("button, a")) return;
      openThisKural();
    });
    card.addEventListener("keydown", (e) => {
      if (e.target !== card) return;
      if (e.key === "Enter" || e.key === " ") {
        e.preventDefault();
        openThisKural();
      }
    });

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
    readBtn.addEventListener("click", (e) => {
      e.stopPropagation();
      openThisKural();
    });

    const copyBtn = document.createElement("button");
    copyBtn.type = "button";
    copyBtn.className = "btn-outline";
    copyBtn.textContent = "நகலெடு";
    copyBtn.addEventListener("click", (e) => {
      e.stopPropagation();
      copyText(buildShareText(kural, activeCollection), "திருக்குறள் நகலெடுக்கப்பட்டது.");
    });

    actions.append(readBtn, copyBtn);

    const shareStrip = document.createElement("div");
    shareStrip.className = "card-share-strip";
    shareStrip.setAttribute("role", "group");
    shareStrip.setAttribute("aria-label", `குறள் ${kural.kuralNumber} பகிர்வு விருப்பங்கள்`);

    const makeCardSocialBtn = (platform, label, ariaLabel, handler) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = `card-social-btn social-${platform}`;
      btn.setAttribute("aria-label", ariaLabel);
      btn.title = ariaLabel;
      btn.appendChild(createSocialIconSvg(platform));
      if (label) {
        const span = document.createElement("span");
        span.textContent = label;
        btn.appendChild(span);
      }
      btn.addEventListener("click", (e) => {
        e.stopPropagation();
        handler();
      });
      return btn;
    };

    const targetCol = activeCollection;
    shareStrip.append(
      makeCardSocialBtn("instagram", "", `குறள் ${kural.kuralNumber} Instagram-இல் படமாகப் பகிர்`, () => shareKuralForInstagram(kural, targetCol)),
      makeCardSocialBtn("whatsapp", "", `குறள் ${kural.kuralNumber} WhatsApp-இல் பகிர்`, () => openExternalShare(buildWhatsAppShareUrl(kural, targetCol))),
      makeCardSocialBtn("facebook", "", `குறள் ${kural.kuralNumber} Facebook-இல் பகிர்`, () => openExternalShare(buildFacebookShareUrl(kural, targetCol))),
      makeCardSocialBtn("x", "", `குறள் ${kural.kuralNumber} X (Twitter)-இல் பகிர்`, () => openExternalShare(buildXShareUrl(kural, targetCol))),
      makeCardSocialBtn("share", "பகிர்", `குறள் ${kural.kuralNumber} பகிர்`, () => shareKuralLink(kural, targetCol))
    );

    card.append(top, couplet, meaning, actions, shareStrip);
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

  function safeUpdateUrl(mutator) {
    try {
      const url = new URL(window.location.href);
      mutator(url);
      if (window.history && typeof window.history.replaceState === "function") {
        window.history.replaceState(null, "", url.pathname + url.search + url.hash);
      }
    } catch {
      // Ignore SecurityError in file:// or restricted WebView contexts
    }
  }

  function isDialogOpen() {
    return Boolean(el.dialog && (el.dialog.open || el.dialog.hasAttribute("open")));
  }

  function showDialogSafely() {
    if (!el.dialog || isDialogOpen()) return;
    if (typeof el.dialog.showModal === "function") {
      try {
        el.dialog.showModal();
        return;
      } catch {
        // Fallback when showModal throws (e.g., restricted WebView / invalid state)
      }
    }
    el.dialog.setAttribute("open", "");
    el.dialog.classList.add("dialog-fallback");
    document.body.classList.add("dialog-fallback-open");
  }

  function handleDialogClosed() {
    openKuralNumber = null;
    el.dialog.classList.remove("dialog-fallback");
    document.body.classList.remove("dialog-fallback-open");
    if (/^#(orig|tv|kural)-\d+$/.test(window.location.hash || "")) {
      safeUpdateUrl((url) => {
        url.hash = "";
      });
    }
  }

  function closeDialogSafely() {
    if (!el.dialog || !isDialogOpen()) return;
    if (
      !el.dialog.classList.contains("dialog-fallback") &&
      typeof el.dialog.close === "function" &&
      el.dialog.open
    ) {
      try {
        el.dialog.close();
        return;
      } catch {
        // Fall through to attribute close
      }
    }
    el.dialog.removeAttribute("open");
    handleDialogClosed();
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
    if (el.dialogDownloadImgBtn) {
      el.dialogDownloadImgBtn.onclick = () => downloadKuralImage(kural, colId);
    }
    if (el.dialogInstagramBtn) {
      el.dialogInstagramBtn.onclick = () => shareKuralForInstagram(kural, colId);
    }
    if (el.dialogWhatsappBtn) {
      el.dialogWhatsappBtn.onclick = () => openExternalShare(buildWhatsAppShareUrl(kural, colId));
    }
    if (el.dialogFacebookBtn) {
      el.dialogFacebookBtn.onclick = () => openExternalShare(buildFacebookShareUrl(kural, colId));
    }
    if (el.dialogXBtn) {
      el.dialogXBtn.onclick = () => openExternalShare(buildXShareUrl(kural, colId));
    }

    if (updateHash) {
      safeUpdateUrl((url) => {
        url.searchParams.set("col", colId);
        url.hash = `${COLLECTIONS[colId].hashPrefix}-${kural.kuralNumber}`;
      });
    }

    showDialogSafely();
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

    el.dialogCloseBtn.addEventListener("click", closeDialogSafely);
    el.dialog.addEventListener("click", (e) => {
      if (e.target === el.dialog) closeDialogSafely();
    });
    el.dialog.addEventListener("close", handleDialogClosed);

    document.addEventListener("keydown", (e) => {
      if (!isDialogOpen() || openKuralNumber === null) return;
      if (e.key === "Escape") {
        e.preventDefault();
        closeDialogSafely();
        return;
      }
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
      apkBtn.setAttribute("rel", "noopener noreferrer");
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
