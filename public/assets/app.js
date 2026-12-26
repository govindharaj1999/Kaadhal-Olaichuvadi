(() => {
  "use strict";

  const PAGE_SIZE = 24;
  const BOOKMARKS_KEY = "kaadhal_thirukkural_bookmarks_v1";
  const OFFICIAL_SITE_URL = "https://ancient-mountain-5bb4.govindharaj716.workers.dev/";
  const CREATOR_ATTRIBUTION = "சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா";
  const SOCIAL_ICON_PATHS = {
    whatsapp: "M20.52 3.48A11.86 11.86 0 0 0 12.06 0C5.5 0 .16 5.34.16 11.9c0 2.1.55 4.14 1.59 5.95L0 24l6.33-1.66a11.86 11.86 0 0 0 5.73 1.46h.01c6.55 0 11.89-5.34 11.89-11.9 0-3.18-1.24-6.17-3.44-8.42Zm-8.46 18.3h-.01a9.9 9.9 0 0 1-5.04-1.38l-.36-.21-3.76.98 1-3.66-.24-.38a9.86 9.86 0 0 1-1.51-5.23c0-5.45 4.44-9.89 9.9-9.89 2.64 0 5.13 1.03 6.99 2.9a9.82 9.82 0 0 1 2.9 7c0 5.45-4.44 9.88-9.87 9.88Zm5.42-7.41c-.3-.15-1.76-.87-2.03-.97-.27-.1-.47-.15-.67.15-.2.3-.77.97-.94 1.16-.17.2-.35.22-.64.08-.3-.15-1.26-.46-2.4-1.48-.89-.79-1.49-1.77-1.66-2.07-.17-.3-.02-.46.13-.6.13-.13.3-.35.45-.52.15-.17.2-.3.3-.5.1-.2.05-.37-.03-.52-.07-.15-.67-1.62-.92-2.21-.24-.58-.49-.5-.67-.51h-.57c-.2 0-.52.08-.79.37-.27.3-1.04 1.02-1.04 2.48 0 1.46 1.07 2.88 1.22 3.08.15.2 2.1 3.21 5.09 4.5.71.31 1.26.49 1.69.63.71.23 1.36.2 1.87.12.57-.09 1.76-.72 2.01-1.42.25-.7.25-1.3.17-1.42-.07-.12-.27-.2-.57-.35Z",
    facebook: "M22.675 0H1.325C.593 0 0 .593 0 1.325v21.351C0 23.407.593 24 1.325 24h11.495v-9.294H9.691v-3.622h3.129V8.413c0-3.1 1.893-4.788 4.659-4.788 1.325 0 2.463.099 2.795.143v3.24l-1.918.001c-1.504 0-1.795.715-1.795 1.763v2.313h3.587l-.467 3.622h-3.12V24h6.116c.73 0 1.323-.593 1.323-1.325V1.325C24 .593 23.407 0 22.675 0Z",
    instagram: "M12 2.163c3.204 0 3.584.012 4.85.07 3.252.148 4.771 1.691 4.919 4.919.058 1.265.069 1.645.069 4.849 0 3.205-.012 3.584-.069 4.849-.149 3.225-1.664 4.771-4.919 4.919-1.266.058-1.644.07-4.85.07-3.204 0-3.584-.012-4.849-.07-3.26-.149-4.771-1.699-4.919-4.92-.058-1.265-.07-1.644-.07-4.849 0-3.204.013-3.583.07-4.849.149-3.227 1.664-4.771 4.919-4.919 1.266-.057 1.645-.069 4.849-.069ZM12 0C8.741 0 8.333.014 7.053.072 2.695.272.273 2.69.073 7.052.014 8.333 0 8.741 0 12c0 3.259.014 3.668.072 4.948.2 4.358 2.618 6.78 6.98 6.98C8.333 23.986 8.741 24 12 24c3.259 0 3.668-.014 4.948-.072 4.354-.2 6.782-2.618 6.979-6.98.059-1.28.073-1.689.073-4.948 0-3.259-.014-3.667-.072-4.947-.196-4.354-2.617-6.78-6.979-6.98C15.668.014 15.259 0 12 0Zm0 5.838a6.162 6.162 0 1 0 0 12.324 6.162 6.162 0 0 0 0-12.324ZM12 16a4 4 0 1 1 0-8 4 4 0 0 1 0 8Zm6.406-11.845a1.44 1.44 0 1 0 0 2.881 1.44 1.44 0 0 0 0-2.881Z",
    x: "M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231Zm-1.161 17.52h1.833L7.084 4.126H5.117Z"
  };

  const COLLECTIONS = {
    thiruvalluvar: {
      id: "thiruvalluvar",
      title: "திருவள்ளுவர் திருக்குறள்",
      shortTitle: "திருவள்ளுவர்",
      badge: "தொகுப்பு 1 • மூல நூல்",
      subtitle: "மூல ஆசிரியர்: திருவள்ளுவர் • தொகுப்பு: கோவிந்தராஜ் – தர்மபுரி • 3 பால்கள் • 133 அதிகாரங்கள்",
      dataUrl: "data/thirukkural_1330.json",
      sections: [
        { id: "all", title: "அனைத்தும்", desc: "திருவள்ளுவர் அருளிய அனைத்து 1,330 மூலத் திருக்குறள்கள் (133 அதிகாரங்கள்)." },
        { id: "tv_arathuppal", title: "அறத்துப்பால்", desc: "குறள்கள் 1–380 • அறம் மற்றும் நல்வாழ்க்கை நெறிகள் (380 குறள்கள்)." },
        { id: "tv_porutpal", title: "பொருட்பால்", desc: "குறள்கள் 381–1080 • ஆட்சி, கல்வி, நட்பு மற்றும் உலக அறிவு (700 குறள்கள்)." },
        { id: "tv_kamathuppal", title: "காமத்துப்பால்", desc: "குறள்கள் 1081–1330 • அகப்பொருளும் அன்பின் ஆழமும் (250 குறள்கள்)." }
      ]
    },
    original: {
      id: "original",
      title: "நம்முடைய காதல் திருக்குறள்",
      shortTitle: "காதல் திருக்குறள்",
      badge: "தொகுப்பு 2 • அசல் படைப்பு",
      subtitle: "படைப்பாளர்: கோவிந்தராஜ் – தர்மபுரி, தமிழ்நாடு, இந்தியா • 10 பிரிவுகள் • பொருள், விளக்கம், எடுத்துக்காட்டு & நெறி",
      dataUrl: "data/original_kaadhal_1330.json",
      sections: [
        { id: "all", title: "அனைத்தும்", desc: "நம்முடைய காதல் திருக்குறளின் 10 பிரிவுகளிலும் உள்ள 1,330 அசல் குறள்கள்." },
        { id: "orig_kaadhal", title: "காதல்", desc: "பார்வையும் சிரிப்பும் இதயத்தில் விதைக்கும் இனிய நேசம் (133 குறள்கள்)." },
        { id: "orig_kaadhal_tholvi", title: "காதல் தோல்வி", desc: "சிதைந்த கனவுகளிலும் மனம் கற்றுக்கொள்ளும் வலிமை (133 குறள்கள்)." },
        { id: "orig_pirivu", title: "பிரிவு", desc: "தூரம் பிரித்தாலும் நெஞ்சில் மாறாத நெருக்கம் (133 குறள்கள்)." },
        { id: "orig_yekkam", title: "ஏக்கம்", desc: "காணத் துடிக்கும் விழிகளின் ஆழமான தவிப்பு (133 குறள்கள்)." },
        { id: "orig_ninaivugal", title: "நினைவுகள்", desc: "காலம் அழிக்க முடியாத இனிமைத் தடயங்கள் (133 குறள்கள்)." },
        { id: "orig_unarvugal", title: "உணர்வுகள்", desc: "வார்த்தைகள் சொல்லத் தயங்கும் மென்மையான இதய அதிர்வு (133 குறள்கள்)." },
        { id: "orig_manavunarvu", title: "மன உணர்ச்சி", desc: "மகிழ்ச்சி, சினம், கண்ணீர் மற்றும் மன அமைதியின் ஆழம் (133 குறள்கள்)." },
        { id: "orig_paasam", title: "பாசம்", desc: "எதிர்பார்ப்பின்றி அரவணைக்கும் தூய அன்பின் கரம் (133 குறள்கள்)." },
        { id: "orig_uravugal", title: "உறவுகள்", desc: "மன்னிப்பும் புரிதலும் வளர்க்கும் நீடித்த பிணைப்பு (133 குறள்கள்)." },
        { id: "orig_vaazhkkai", title: "வாழ்க்கை", desc: "வலிகளையும் அனுபவங்களையும் ஒளியாக மாற்றும் பயணம் (133 குறள்கள்)." }
      ]
    }
  };

  const store = {
    thiruvalluvar: { items: [], byNumber: new Map(), sectionMap: new Map(), loaded: false, error: null },
    original: { items: [], byNumber: new Map(), sectionMap: new Map(), loaded: false, error: null }
  };

  for (const colKey of Object.keys(COLLECTIONS)) {
    store[colKey].sectionMap = new Map(COLLECTIONS[colKey].sections.map((s) => [s.id, s.title]));
  }

  // Per-collection filter state so switching back keeps reader's spot
  const colState = {
    thiruvalluvar: { section: "all", chapter: "", query: "", page: 1 },
    original: { section: "all", chapter: "", query: "", page: 1 }
  };

  let searchScope = "all";
  let globalQuery = "";
  let searchPage = 1;
  let currentRoute = { view: "home" };
  let activeVerseContext = null;
  let bookmarks = loadBookmarks();
  let toastTimer = null;

  // DOM Elements
  const el = {
    main: document.getElementById("main-content"),
    globalStatus: document.getElementById("global-status"),
    navLinks: Array.from(document.querySelectorAll(".nav-link")),
    navBookmarkCount: document.getElementById("nav-bookmark-count"),
    viewHome: document.getElementById("view-home"),
    viewCollection: document.getElementById("view-collection"),
    viewSearch: document.getElementById("view-search"),
    viewBookmarks: document.getElementById("view-bookmarks"),
    viewVerse: document.getElementById("view-verse"),

    homeStatTv: document.getElementById("home-stat-tv"),
    homeStatOrig: document.getElementById("home-stat-orig"),
    homeStatTotal: document.getElementById("home-stat-total"),
    portalTvCount: document.getElementById("portal-tv-count"),
    portalOrigCount: document.getElementById("portal-orig-count"),
    homeSampleTv: document.getElementById("home-sample-tv"),
    homeSampleOrig: document.getElementById("home-sample-orig"),
    homeSearchForm: document.getElementById("home-search-form"),
    homeSearchInput: document.getElementById("home-search-input"),
    homeRandomBtn: document.getElementById("home-random-btn"),
    inviteSection: document.getElementById("invite-friends-section"),
    currentSiteUrl: document.getElementById("current-site-url"),
    copySiteLinkBtn: document.getElementById("copy-site-link-btn"),
    inviteMessagePreview: document.getElementById("invite-message-preview"),
    inviteWhatsappBtn: document.getElementById("invite-whatsapp-btn"),
    inviteFacebookBtn: document.getElementById("invite-facebook-btn"),
    inviteInstagramBtn: document.getElementById("invite-instagram-btn"),
    inviteXBtn: document.getElementById("invite-x-btn"),
    inviteCopyTextBtn: document.getElementById("invite-copy-text-btn"),
    inviteCopyLinkBtn: document.getElementById("invite-copy-link-btn"),
    inviteShareBtn: document.getElementById("invite-share-btn"),
    qrSection: document.getElementById("qr-code-section"),
    qrOfficialUrl: document.getElementById("qr-official-url"),
    qrDownloadBtn: document.getElementById("qr-download-btn"),
    qrShareBtn: document.getElementById("qr-share-site-btn"),
    qrCopyUrlBtn: document.getElementById("qr-copy-url-btn"),
    qrPrintBtn: document.getElementById("qr-print-btn"),

    colBadge: document.getElementById("col-badge"),
    colTitle: document.getElementById("col-title"),
    colSubtitle: document.getElementById("col-subtitle"),
    switchTvBtn: document.getElementById("switch-tv-btn"),
    switchOrigBtn: document.getElementById("switch-orig-btn"),
    colSectionPills: document.getElementById("col-section-pills"),
    colSectionDesc: document.getElementById("col-section-desc"),
    colSearchInput: document.getElementById("col-search-input"),
    colClearSearch: document.getElementById("col-clear-search"),
    colChapterSelect: document.getElementById("col-chapter-select"),
    colJumpForm: document.getElementById("col-jump-form"),
    colJumpInput: document.getElementById("col-jump-input"),
    colResultSummary: document.getElementById("col-result-summary"),
    colEmptyState: document.getElementById("col-empty-state"),
    colCardsGrid: document.getElementById("col-cards-grid"),
    colPagination: document.getElementById("col-pagination"),
    colPrevPage: document.getElementById("col-prev-page"),
    colNextPage: document.getElementById("col-next-page"),
    colPageIndicator: document.getElementById("col-page-indicator"),

    globalSearchInput: document.getElementById("global-search-input"),
    globalClearSearch: document.getElementById("global-clear-search"),
    searchScopeButtons: Array.from(document.querySelectorAll("[data-search-scope]")),
    searchResultSummary: document.getElementById("search-result-summary"),
    searchEmptyState: document.getElementById("search-empty-state"),
    searchResultsGrid: document.getElementById("search-results-grid"),
    searchPagination: document.getElementById("search-pagination"),
    searchPrevPage: document.getElementById("search-prev-page"),
    searchNextPage: document.getElementById("search-next-page"),
    searchPageIndicator: document.getElementById("search-page-indicator"),

    clearBookmarksBtn: document.getElementById("clear-bookmarks-btn"),
    bookmarksSummary: document.getElementById("bookmarks-summary"),
    bookmarksEmptyState: document.getElementById("bookmarks-empty-state"),
    bookmarksGrid: document.getElementById("bookmarks-grid"),

    verseBackLink: document.getElementById("verse-back-link"),
    verseOtherColLink: document.getElementById("verse-other-col-link"),
    verseColBadge: document.getElementById("verse-col-badge"),
    verseNumBadge: document.getElementById("verse-num-badge"),
    verseChapterHeading: document.getElementById("verse-chapter-heading"),
    verseSectionLabel: document.getElementById("verse-section-label"),
    verseLine1: document.getElementById("verse-line1"),
    verseLine2: document.getElementById("verse-line2"),
    verseAuthorLine: document.getElementById("verse-author-line"),
    verseMeaning: document.getElementById("verse-meaning"),
    verseExplanationBlock: document.getElementById("verse-explanation-block"),
    verseExplanation: document.getElementById("verse-explanation"),
    verseExampleBlock: document.getElementById("verse-example-block"),
    verseExample: document.getElementById("verse-example"),
    verseLessonBlock: document.getElementById("verse-lesson-block"),
    verseLesson: document.getElementById("verse-lesson"),
    verseAttribution: document.getElementById("verse-attribution"),
    verseBookmarkBtn: document.getElementById("verse-bookmark-btn"),
    verseCopyBtn: document.getElementById("verse-copy-btn"),
    verseShareBtn: document.getElementById("verse-share-btn"),
    verseCopyLinkBtn: document.getElementById("verse-copy-link-btn"),
    verseWhatsappBtn: document.getElementById("verse-whatsapp-btn"),
    verseFacebookBtn: document.getElementById("verse-facebook-btn"),
    verseInstagramBtn: document.getElementById("verse-instagram-btn"),
    verseXBtn: document.getElementById("verse-x-btn"),
    versePrevLink: document.getElementById("verse-prev-link"),
    verseNextLink: document.getElementById("verse-next-link"),

    toast: document.getElementById("toast")
  };

  // Helpers
  function loadBookmarks() {
    try {
      const raw = window.localStorage.getItem(BOOKMARKS_KEY);
      if (!raw) return new Set();
      const arr = JSON.parse(raw);
      return Array.isArray(arr) ? new Set(arr.filter((v) => typeof v === "string")) : new Set();
    } catch {
      return new Set();
    }
  }

  function saveBookmarks() {
    try {
      window.localStorage.setItem(BOOKMARKS_KEY, JSON.stringify(Array.from(bookmarks)));
    } catch {
      // Ignore storage quota/private mode errors
    }
    updateBookmarkBadge();
  }

  function bookmarkKey(colId, num) {
    return `${colId}:${num}`;
  }

  function toggleBookmark(colId, num) {
    const key = bookmarkKey(colId, num);
    if (bookmarks.has(key)) {
      bookmarks.delete(key);
      saveBookmarks();
      showToast("புத்தகக்குறி நீக்கப்பட்டது.");
      return false;
    }
    bookmarks.add(key);
    saveBookmarks();
    showToast("குறள் சேமிக்கப்பட்டது.");
    return true;
  }

  function updateBookmarkBadge() {
    const count = bookmarks.size;
    el.navBookmarkCount.textContent = String(count);
    el.navBookmarkCount.hidden = count === 0;
  }

  function getChapterKey(kural) {
    return `${kural.sectionId}|${kural.chapterNumber}|${kural.chapterName}`;
  }

  function getVerseDirectUrl(colId, num) {
    return `${OFFICIAL_SITE_URL}#verse/${colId}/${num}`;
  }

  function getSiteRootUrl() {
    return OFFICIAL_SITE_URL;
  }

  function showToast(msg) {
    el.toast.textContent = msg;
    el.toast.hidden = false;
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(() => { el.toast.hidden = true; }, 2800);
  }

  async function copyText(text, okMsg) {
    let copied = false;

    if (navigator.clipboard && window.isSecureContext && typeof navigator.clipboard.writeText === "function") {
      try {
        await navigator.clipboard.writeText(text);
        copied = true;
      } catch {
        copied = false;
      }
    }

    if (!copied && document && document.body && typeof document.execCommand === "function") {
      const ta = document.createElement("textarea");
      ta.value = text;
      ta.setAttribute("readonly", "");
      ta.style.position = "fixed";
      ta.style.left = "-9999px";
      ta.style.top = "0";
      try {
        document.body.appendChild(ta);
        ta.focus();
        ta.select();
        copied = document.execCommand("copy") === true;
      } catch {
        copied = false;
      } finally {
        if (ta.parentNode) {
          ta.parentNode.removeChild(ta);
        }
      }
    }

    if (copied) {
      showToast(okMsg);
      return true;
    }

    showToast("நகலெடுக்க முடியவில்லை. தயவுசெய்து கைமுறையாக நகலெடுக்கவும்.");
    return false;
  }

  function getCreatorLine(kural) {
    const raw = (kural && kural.creatorAttribution ? kural.creatorAttribution : "").trim();
    if (raw.includes("கோவிந்தராஜன்") && raw.includes("Govindharaj")) {
      return raw;
    }
    return CREATOR_ATTRIBUTION;
  }

  function buildShareText(kural, colId, includeUrl = true) {
    const meta = COLLECTIONS[colId];
    const secLabel = store[colId].sectionMap.get(kural.sectionId) || kural.paalName || "";
    const url = getVerseDirectUrl(colId, kural.kuralNumber);
    const lines = [
      "காதல் திருக்குறள்",
      meta.title,
      kural.originalAuthor ? `மூல ஆசிரியர்: ${kural.originalAuthor}` : "",
      `படைப்பாளர் / தொகுப்பு: ${getCreatorLine(kural)}`,
      `குறள் எண்: ${kural.kuralNumber}${secLabel ? " • " + secLabel : ""}`,
      `அதிகாரம்: ${kural.chapterName}`,
      "",
      kural.line1,
      kural.line2,
      "",
      `பொருள்: ${kural.meaning || ""}`,
      includeUrl ? "" : "",
      includeUrl ? `படிக்க: ${url}` : ""
    ].filter((line, i, arr) => !(line === "" && (i === 0 || arr[i - 1] === "")));
    return lines.join("\n").replace(/\n{3,}/g, "\n\n").trim();
  }

  function buildShortXShareText(kural, colId) {
    const meta = COLLECTIONS[colId];
    return [
      `${meta.title} — குறள் ${kural.kuralNumber}`,
      kural.line1,
      kural.line2,
      `— ${CREATOR_ATTRIBUTION.split(" – ")[0]}`
    ].join("\n");
  }

  function buildInviteMessage(includeUrl = true) {
    const lines = [
      "காதல் திருக்குறள் — தமிழ் இலக்கிய உலகம்",
      "",
      "திருவள்ளுவர் திருக்குறள் (1,330) மற்றும் நம்முடைய காதல் திருக்குறள் (1,330) ஆகிய இரு முழுத் தொகுப்புகளையும் (மொத்தம் 2,660 குறள்கள்) பொருள், விளக்கம் மற்றும் தேடலுடன் உள்நுழைவு இன்றி இலவசமாகப் படிக்கலாம்.",
      "",
      `படைப்பாளர் / தொகுப்பு: ${CREATOR_ATTRIBUTION}`
    ];
    if (includeUrl) {
      lines.push("", `இணையதளம்: ${getSiteRootUrl()}`);
    }
    return lines.join("\n");
  }

  function getWhatsAppShareUrl(text) {
    return `https://wa.me/?text=${encodeURIComponent(text)}`;
  }

  function getFacebookShareUrl(url, quote) {
    return `https://www.facebook.com/sharer/sharer.php?u=${encodeURIComponent(url)}&quote=${encodeURIComponent(quote)}`;
  }

  function getXShareUrl(text, url) {
    return `https://twitter.com/intent/tweet?text=${encodeURIComponent(text)}&url=${encodeURIComponent(url)}`;
  }

  function openExternalShareUrl(url) {
    try {
      const parsed = new URL(url);
      if (parsed.protocol !== "https:") {
        showToast("பாதுகாப்பற்ற பகிர்வு இணைப்பு தடுக்கப்பட்டது.");
        return false;
      }
    } catch {
      showToast("பகிர்வு இணைப்பை உருவாக்க முடியவில்லை.");
      return false;
    }

    try {
      const win = window.open(url, "_blank", "noopener,noreferrer");
      if (!win) {
        showToast("பாப்-அப் தடுக்கப்பட்டுள்ளது. அனுமதிக்கவும் அல்லது இணைப்பை நகலெடுத்துப் பகிரவும்.");
        return false;
      }
      return true;
    } catch {
      showToast("பகிர்வுப் பக்கத்தைத் திறக்க முடியவில்லை. இணைப்பை நகலெடுத்துப் பகிரவும்.");
      return false;
    }
  }

  async function shareViaNativeOrFallback({ title, text, url, fallbackText, fallbackOkMsg }) {
    if (navigator && typeof navigator.share === "function") {
      try {
        await navigator.share({ title, text, url });
        return "shared";
      } catch (err) {
        if (err && err.name === "AbortError") {
          return "cancelled";
        }
      }
    }
    const ok = await copyText(fallbackText, fallbackOkMsg);
    return ok ? "copied" : "failed";
  }

  async function shareForInstagram({ title, text, url, fallbackText }) {
    if (navigator && typeof navigator.share === "function") {
      try {
        await navigator.share({ title, text, url });
        return "shared";
      } catch (err) {
        if (err && err.name === "AbortError") {
          return "cancelled";
        }
      }
    }
    const ok = await copyText(
      fallbackText,
      "Instagram இணையதளத்தில் நேரடி பதிவை ஆதரிக்காது. உரையும் இணைப்பும் நகலெடுக்கப்பட்டன — Instagram-இல் ஒட்டிப் பகிரவும்."
    );
    return ok ? "copied" : "failed";
  }

  function shareOfficialWebsite() {
    return shareViaNativeOrFallback({
      title: "காதல் திருக்குறள் — 2,660 திருக்குறள்கள்",
      text: buildInviteMessage(false),
      url: getSiteRootUrl(),
      fallbackText: buildInviteMessage(true),
      fallbackOkMsg: "அழைப்புச் செய்தியும் இணைப்பும் நகலெடுக்கப்பட்டன."
    });
  }

  function printQrPoster() {
    if (document.body && document.body.classList) {
      document.body.classList.add("print-qr-only");
    }
    const cleanup = () => {
      if (document.body && document.body.classList) {
        document.body.classList.remove("print-qr-only");
      }
      if (typeof window.removeEventListener === "function") {
        window.removeEventListener("afterprint", cleanup);
      }
    };
    if (typeof window.addEventListener === "function") {
      window.addEventListener("afterprint", cleanup);
    }
    if (typeof window.print === "function") {
      window.print();
    } else {
      cleanup();
      showToast("இந்த உலாவியில் அச்சிடு வசதி ஆதரிக்கப்படவில்லை.");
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

  function shareVerse(kural, colId) {
    const url = getVerseDirectUrl(colId, kural.kuralNumber);
    const textWithoutUrl = buildShareText(kural, colId, false);
    const textWithUrl = buildShareText(kural, colId, true);
    return shareViaNativeOrFallback({
      title: `${COLLECTIONS[colId].title} #${kural.kuralNumber}`,
      text: textWithoutUrl,
      url,
      fallbackText: textWithUrl,
      fallbackOkMsg: "குறள் மற்றும் இணைப்பு நகலெடுக்கப்பட்டது."
    });
  }

  function shareVerseWhatsApp(kural, colId) {
    return openExternalShareUrl(getWhatsAppShareUrl(buildShareText(kural, colId, true)));
  }

  function shareVerseFacebook(kural, colId) {
    const url = getVerseDirectUrl(colId, kural.kuralNumber);
    return openExternalShareUrl(getFacebookShareUrl(url, buildShareText(kural, colId, false)));
  }

  function shareVerseInstagram(kural, colId) {
    const url = getVerseDirectUrl(colId, kural.kuralNumber);
    return shareForInstagram({
      title: `${COLLECTIONS[colId].title} #${kural.kuralNumber}`,
      text: buildShareText(kural, colId, false),
      url,
      fallbackText: buildShareText(kural, colId, true)
    });
  }

  function shareVerseX(kural, colId) {
    const url = getVerseDirectUrl(colId, kural.kuralNumber);
    return openExternalShareUrl(getXShareUrl(buildShortXShareText(kural, colId), url));
  }

  function matchesQuery(kural, colId, rawQuery) {
    const q = rawQuery.trim().toLowerCase();
    if (!q) return true;
    if (/^\d+$/.test(q)) {
      return kural.kuralNumber === Number(q) || String(kural.kuralNumber).includes(q);
    }
    const secLabel = store[colId].sectionMap.get(kural.sectionId) || "";
    const haystack = [
      kural.line1,
      kural.line2,
      kural.meaning,
      kural.explanation || "",
      kural.realLifeExample || "",
      kural.lifeLesson || "",
      kural.chapterName,
      kural.paalName || "",
      kural.originalAuthor || "",
      secLabel
    ].join(" ").toLowerCase();
    return haystack.includes(q);
  }

  function createKuralCard(kural, colId, showColBadge = false) {
    const secLabel = store[colId].sectionMap.get(kural.sectionId) || kural.paalName || "";
    const saved = bookmarks.has(bookmarkKey(colId, kural.kuralNumber));

    const card = document.createElement("article");
    card.className = "kural-card";
    card.setAttribute("role", "button");
    card.tabIndex = 0;
    card.setAttribute("aria-label", `குறள் ${kural.kuralNumber} — ${kural.chapterName} முழு விளக்கம் திறக்க`);
    const openThisVerse = () => navigateTo(`#verse/${colId}/${kural.kuralNumber}`);
    card.addEventListener("click", (e) => {
      if (e.target && e.target.closest && e.target.closest("button, a")) return;
      openThisVerse();
    });
    card.addEventListener("keydown", (e) => {
      if (e.target !== card) return;
      if (e.key === "Enter" || e.key === " ") {
        e.preventDefault();
        openThisVerse();
      }
    });

    const top = document.createElement("div");
    top.className = "card-top";

    const badges = document.createElement("div");
    badges.className = "card-badges";

    const numPill = document.createElement("span");
    numPill.className = "number-pill";
    numPill.textContent = `குறள் ${kural.kuralNumber}`;
    badges.appendChild(numPill);

    if (showColBadge) {
      const colPill = document.createElement("span");
      colPill.className = colId === "thiruvalluvar" ? "seal-pill" : "collection-pill";
      colPill.textContent = COLLECTIONS[colId].shortTitle;
      badges.appendChild(colPill);
    }

    const chap = document.createElement("span");
    chap.className = "card-chapter";
    chap.textContent = secLabel ? `${secLabel} • ${kural.chapterName}` : kural.chapterName;
    top.append(badges, chap);

    const couplet = document.createElement("blockquote");
    couplet.className = "card-couplet";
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

    const openLink = document.createElement("a");
    openLink.href = `#verse/${colId}/${kural.kuralNumber}`;
    openLink.className = "btn-primary";
    openLink.textContent = "முழு விளக்கம் படிக்க";

    const bmBtn = document.createElement("button");
    bmBtn.type = "button";
    bmBtn.className = "btn-outline" + (saved ? " bookmarked" : "");
    bmBtn.textContent = saved ? "★ சேமித்தது" : "☆ சேமி";
    bmBtn.setAttribute("aria-pressed", String(saved));
    bmBtn.addEventListener("click", () => {
      const nowSaved = toggleBookmark(colId, kural.kuralNumber);
      bmBtn.classList.toggle("bookmarked", nowSaved);
      bmBtn.textContent = nowSaved ? "★ சேமித்தது" : "☆ சேமி";
      bmBtn.setAttribute("aria-pressed", String(nowSaved));
      if (currentRoute.view === "bookmarks") renderBookmarksView();
    });

    actions.append(openLink, bmBtn);

    const shareStrip = document.createElement("div");
    shareStrip.className = "card-share-strip";
    shareStrip.setAttribute("role", "group");
    shareStrip.setAttribute("aria-label", `குறள் ${kural.kuralNumber} பகிர்வு விருப்பங்கள்`);

    const copyTextBtn = document.createElement("button");
    copyTextBtn.type = "button";
    copyTextBtn.className = "card-share-btn";
    copyTextBtn.textContent = "உரை";
    copyTextBtn.title = "குறள் உரையை நகலெடு";
    copyTextBtn.setAttribute("aria-label", `குறள் ${kural.kuralNumber} உரையை நகலெடு`);
    copyTextBtn.addEventListener("click", () => copyText(buildShareText(kural, colId, true), "திருக்குறள் உரை நகலெடுக்கப்பட்டது."));

    const copyLinkBtn = document.createElement("button");
    copyLinkBtn.type = "button";
    copyLinkBtn.className = "card-share-btn";
    copyLinkBtn.textContent = "இணைப்பு";
    copyLinkBtn.title = "குறள் இணைப்பை நகலெடு";
    copyLinkBtn.setAttribute("aria-label", `குறள் ${kural.kuralNumber} இணைப்பை நகலெடு`);
    copyLinkBtn.addEventListener("click", () => copyText(getVerseDirectUrl(colId, kural.kuralNumber), "நேரடி குறள் இணைப்பு நகலெடுக்கப்பட்டது."));

    const shareBtn = document.createElement("button");
    shareBtn.type = "button";
    shareBtn.className = "card-share-btn";
    shareBtn.textContent = "பகிர்";
    shareBtn.title = "குறளைப் பகிர்";
    shareBtn.setAttribute("aria-label", `குறள் ${kural.kuralNumber} பகிர்`);
    shareBtn.addEventListener("click", () => shareVerse(kural, colId));

    const waBtn = document.createElement("button");
    waBtn.type = "button";
    waBtn.className = "card-social-btn social-whatsapp";
    waBtn.title = "WhatsApp-இல் பகிர்";
    waBtn.setAttribute("aria-label", `குறள் ${kural.kuralNumber} WhatsApp-இல் பகிர்`);
    waBtn.appendChild(createSocialIconSvg("whatsapp"));
    waBtn.addEventListener("click", () => shareVerseWhatsApp(kural, colId));

    const fbBtn = document.createElement("button");
    fbBtn.type = "button";
    fbBtn.className = "card-social-btn social-facebook";
    fbBtn.title = "Facebook-இல் பகிர்";
    fbBtn.setAttribute("aria-label", `குறள் ${kural.kuralNumber} Facebook-இல் பகிர்`);
    fbBtn.appendChild(createSocialIconSvg("facebook"));
    fbBtn.addEventListener("click", () => shareVerseFacebook(kural, colId));

    const igBtn = document.createElement("button");
    igBtn.type = "button";
    igBtn.className = "card-social-btn social-instagram";
    igBtn.title = "Instagram-இல் பகிர் (பகிர்வுத் தாள் / நகலெடு)";
    igBtn.setAttribute("aria-label", `குறள் ${kural.kuralNumber} Instagram-இல் பகிர்`);
    igBtn.appendChild(createSocialIconSvg("instagram"));
    igBtn.addEventListener("click", () => shareVerseInstagram(kural, colId));

    const xBtn = document.createElement("button");
    xBtn.type = "button";
    xBtn.className = "card-social-btn social-x";
    xBtn.title = "X (Twitter)-இல் பகிர்";
    xBtn.setAttribute("aria-label", `குறள் ${kural.kuralNumber} X (Twitter)-இல் பகிர்`);
    xBtn.appendChild(createSocialIconSvg("x"));
    xBtn.addEventListener("click", () => shareVerseX(kural, colId));

    shareStrip.append(copyTextBtn, copyLinkBtn, shareBtn, waBtn, fbBtn, igBtn, xBtn);
    card.append(top, couplet, meaning, actions, shareStrip);
    return card;
  }

  function renderSampleBox(container, kural, colId) {
    if (!kural) {
      container.replaceChildren();
      return;
    }
    const meta = document.createElement("p");
    meta.className = "sample-box-meta";
    meta.textContent = `இன்றைய குறள் #${kural.kuralNumber} • ${kural.chapterName}`;
    const lines = document.createElement("p");
    lines.className = "sample-box-lines";
    const s1 = document.createElement("span");
    s1.textContent = kural.line1;
    const s2 = document.createElement("span");
    s2.textContent = kural.line2;
    lines.append(s1, s2);
    container.replaceChildren(meta, lines);
  }

  function renderHomeView() {
    const tv = store.thiruvalluvar.items;
    const orig = store.original.items;
    const tvLen = tv.length;
    const origLen = orig.length;

    el.homeStatTv.textContent = store.thiruvalluvar.loaded ? tvLen.toLocaleString("en-US") : "—";
    el.homeStatOrig.textContent = store.original.loaded ? origLen.toLocaleString("en-US") : "—";
    el.homeStatTotal.textContent = (tvLen + origLen) > 0 ? (tvLen + origLen).toLocaleString("en-US") : "—";
    el.portalTvCount.textContent = `${tvLen.toLocaleString("en-US")} குறள்கள்`;
    el.portalOrigCount.textContent = `${origLen.toLocaleString("en-US")} குறள்கள்`;

    const now = new Date();
    const dayKey = Math.floor(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()) / 86400000);
    if (tvLen > 0) renderSampleBox(el.homeSampleTv, tv[Math.abs(dayKey) % tvLen], "thiruvalluvar");
    if (origLen > 0) renderSampleBox(el.homeSampleOrig, orig[Math.abs(dayKey) % origLen], "original");
    const rootUrl = getSiteRootUrl();
    el.currentSiteUrl.textContent = rootUrl;
    if (typeof el.currentSiteUrl.setAttribute === "function") {
      el.currentSiteUrl.setAttribute("href", rootUrl);
    }
    if (el.qrOfficialUrl) {
      el.qrOfficialUrl.textContent = rootUrl;
      if (typeof el.qrOfficialUrl.setAttribute === "function") {
        el.qrOfficialUrl.setAttribute("href", rootUrl);
      }
    }
    if (el.inviteMessagePreview) {
      el.inviteMessagePreview.textContent = buildInviteMessage(true);
    }
  }

  function renderCollectionView(colId) {
    const meta = COLLECTIONS[colId];
    const data = store[colId];
    const st = colState[colId];

    el.colBadge.textContent = meta.badge;
    el.colTitle.textContent = meta.title;
    el.colSubtitle.textContent = meta.subtitle;
    el.switchTvBtn.classList.toggle("active", colId === "thiruvalluvar");
    el.switchOrigBtn.classList.toggle("active", colId === "original");

    if (!data.loaded) {
      el.colCardsGrid.replaceChildren();
      el.colPagination.hidden = true;
      el.colEmptyState.textContent = data.error
        ? `${meta.title} தரவுக்கோப்பை (${meta.dataUrl}) ஏற்ற முடியவில்லை.`
        : `${meta.title} ஏற்றப்படுகின்றன…`;
      el.colEmptyState.classList.toggle("error", Boolean(data.error));
      el.colEmptyState.hidden = false;
      el.colResultSummary.textContent = "";
      return;
    }

    // Section / Paal pills
    const pillFrag = document.createDocumentFragment();
    for (const sec of meta.sections) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.role = "tab";
      btn.className = "section-pill" + (st.section === sec.id ? " active" : "");
      btn.setAttribute("aria-selected", String(st.section === sec.id));
      const count = sec.id === "all"
        ? data.items.length
        : data.items.filter((k) => k.sectionId === sec.id).length;
      btn.textContent = `${sec.title} (${count})`;
      btn.addEventListener("click", () => {
        st.section = sec.id;
        st.chapter = "";
        st.page = 1;
        renderCollectionView(colId);
      });
      pillFrag.appendChild(btn);
    }
    el.colSectionPills.replaceChildren(pillFrag);
    const activeSec = meta.sections.find((s) => s.id === st.section) || meta.sections[0];
    el.colSectionDesc.textContent = activeSec.desc;

    // Chapter select
    const chapterSource = st.section === "all"
      ? data.items
      : data.items.filter((k) => k.sectionId === st.section);
    const chapterMap = new Map();
    for (const k of chapterSource) {
      const key = getChapterKey(k);
      if (!chapterMap.has(key)) {
        const prefix = colId === "thiruvalluvar" ? `${k.chapterNumber}. ` : "";
        const secTitle = data.sectionMap.get(k.sectionId) || k.paalName || "";
        chapterMap.set(key, st.section === "all" && secTitle ? `${secTitle} — ${prefix}${k.chapterName}` : `${prefix}${k.chapterName}`);
      }
    }
    const optFrag = document.createDocumentFragment();
    const allOpt = document.createElement("option");
    allOpt.value = "";
    allOpt.textContent = `அனைத்து அதிகாரங்கள் (${chapterMap.size})`;
    optFrag.appendChild(allOpt);
    for (const [key, label] of chapterMap.entries()) {
      const opt = document.createElement("option");
      opt.value = key;
      opt.textContent = label;
      if (key === st.chapter) opt.selected = true;
      optFrag.appendChild(opt);
    }
    el.colChapterSelect.replaceChildren(optFrag);

    el.colSearchInput.value = st.query;
    el.colClearSearch.hidden = st.query.trim().length === 0;

    // Filter
    const matched = data.items.filter((k) => {
      if (st.section !== "all" && k.sectionId !== st.section) return false;
      if (st.chapter && getChapterKey(k) !== st.chapter) return false;
      return matchesQuery(k, colId, st.query);
    });

    el.colResultSummary.textContent = `காட்டப்படும் குறள்கள்: ${matched.length} / ${data.items.length}`;

    if (matched.length === 0) {
      el.colCardsGrid.replaceChildren();
      el.colEmptyState.classList.remove("error");
      el.colEmptyState.textContent = "தேடிய சொல்லுக்குப் பொருத்தமான குறள் கிடைக்கவில்லை.";
      el.colEmptyState.hidden = false;
      el.colPagination.hidden = true;
      return;
    }

    el.colEmptyState.hidden = true;
    const totalPages = Math.max(1, Math.ceil(matched.length / PAGE_SIZE));
    if (st.page > totalPages) st.page = totalPages;
    const start = (st.page - 1) * PAGE_SIZE;
    const pageItems = matched.slice(start, start + PAGE_SIZE);

    const cardFrag = document.createDocumentFragment();
    for (const k of pageItems) cardFrag.appendChild(createKuralCard(k, colId, false));
    el.colCardsGrid.replaceChildren(cardFrag);

    el.colPagination.hidden = totalPages <= 1;
    el.colPageIndicator.textContent = `பக்கம் ${st.page} / ${totalPages}`;
    el.colPrevPage.disabled = st.page <= 1;
    el.colNextPage.disabled = st.page >= totalPages;
  }

  function renderSearchView() {
    el.globalSearchInput.value = globalQuery;
    el.globalClearSearch.hidden = globalQuery.trim().length === 0;
    for (const btn of el.searchScopeButtons) {
      const active = btn.getAttribute("data-search-scope") === searchScope;
      btn.classList.toggle("active", active);
      btn.setAttribute("aria-selected", String(active));
    }

    const q = globalQuery.trim();
    if (!q) {
      el.searchResultsGrid.replaceChildren();
      el.searchPagination.hidden = true;
      el.searchResultSummary.textContent = "தேடத் தொடங்க மேலே குறள் எண், அதிகாரம் அல்லது தமிழ் சொல்லை உள்ளிடவும்.";
      el.searchEmptyState.classList.remove("error");
      el.searchEmptyState.textContent = "உதாரணம்: 'அகர', 'காதல்', 'நட்பு', 'பிரிவு', 'கடவுள் வாழ்த்து' அல்லது '1330'.";
      el.searchEmptyState.hidden = false;
      return;
    }

    const scopes = searchScope === "all" ? ["thiruvalluvar", "original"] : [searchScope];
    const results = [];
    for (const colId of scopes) {
      for (const k of store[colId].items) {
        if (matchesQuery(k, colId, q)) results.push({ colId, kural: k });
      }
    }

    el.searchResultSummary.textContent = `"${q}" — கிடைத்த குறள்கள்: ${results.length}`;
    if (results.length === 0) {
      el.searchResultsGrid.replaceChildren();
      el.searchPagination.hidden = true;
      el.searchEmptyState.classList.remove("error");
      el.searchEmptyState.textContent = `"${q}" என்பதற்குப் பொருத்தமான குறள்கள் எதுவும் கிடைக்கவில்லை.`;
      el.searchEmptyState.hidden = false;
      return;
    }

    el.searchEmptyState.hidden = true;
    const totalPages = Math.max(1, Math.ceil(results.length / PAGE_SIZE));
    if (searchPage > totalPages) searchPage = totalPages;
    const start = (searchPage - 1) * PAGE_SIZE;
    const pageItems = results.slice(start, start + PAGE_SIZE);

    const frag = document.createDocumentFragment();
    for (const item of pageItems) frag.appendChild(createKuralCard(item.kural, item.colId, true));
    el.searchResultsGrid.replaceChildren(frag);

    el.searchPagination.hidden = totalPages <= 1;
    el.searchPageIndicator.textContent = `பக்கம் ${searchPage} / ${totalPages}`;
    el.searchPrevPage.disabled = searchPage <= 1;
    el.searchNextPage.disabled = searchPage >= totalPages;
  }

  function renderBookmarksView() {
    const entries = [];
    for (const key of bookmarks) {
      const [colId, numStr] = key.split(":");
      const kural = store[colId]?.byNumber.get(Number(numStr));
      if (kural) entries.push({ colId, kural });
    }
    el.clearBookmarksBtn.hidden = entries.length === 0;
    el.bookmarksSummary.textContent = `சேமித்த குறள்கள்: ${entries.length}`;

    if (entries.length === 0) {
      el.bookmarksGrid.replaceChildren();
      el.bookmarksEmptyState.hidden = false;
      return;
    }

    el.bookmarksEmptyState.hidden = true;
    const frag = document.createDocumentFragment();
    for (const entry of entries) frag.appendChild(createKuralCard(entry.kural, entry.colId, true));
    el.bookmarksGrid.replaceChildren(frag);
  }

  function renderVerseView(colId, num) {
    const meta = COLLECTIONS[colId];
    const data = store[colId];
    const kural = data.byNumber.get(Number(num));
    if (!kural) {
      navigateTo(`#collection/${colId}`);
      showToast("கேட்ட குறள் எண் கிடைக்கவில்லை.");
      return;
    }

    activeVerseContext = { colId, kuralNumber: kural.kuralNumber };
    const secLabel = data.sectionMap.get(kural.sectionId) || kural.paalName || "";
    const otherCol = colId === "thiruvalluvar" ? "original" : "thiruvalluvar";

    el.verseBackLink.href = `#collection/${colId}`;
    el.verseBackLink.textContent = `← ${meta.shortTitle} பட்டியல்`;
    el.verseOtherColLink.href = `#verse/${otherCol}/${kural.kuralNumber}`;
    el.verseOtherColLink.textContent = `${COLLECTIONS[otherCol].shortTitle} #${kural.kuralNumber} →`;

    el.verseColBadge.textContent = meta.title;
    el.verseNumBadge.textContent = `குறள் எண்: ${kural.kuralNumber}`;
    el.verseChapterHeading.textContent = colId === "thiruvalluvar"
      ? `அதிகாரம் ${kural.chapterNumber}: ${kural.chapterName}`
      : `அதிகாரம்: ${kural.chapterName}`;
    el.verseSectionLabel.textContent = secLabel;
    el.verseLine1.textContent = kural.line1;
    el.verseLine2.textContent = kural.line2;

    if (kural.originalAuthor) {
      el.verseAuthorLine.textContent = `மூல ஆசிரியர்: ${kural.originalAuthor}`;
      el.verseAuthorLine.hidden = false;
    } else {
      el.verseAuthorLine.hidden = true;
    }

    el.verseMeaning.textContent = kural.meaning || "பொருள் மூலத் தரவில் இடம்பெறவில்லை.";
    el.verseExplanationBlock.hidden = !(kural.explanation && kural.explanation.trim());
    el.verseExplanation.textContent = kural.explanation || "";
    el.verseExampleBlock.hidden = !(kural.realLifeExample && kural.realLifeExample.trim());
    el.verseExample.textContent = kural.realLifeExample || "";
    el.verseLessonBlock.hidden = !(kural.lifeLesson && kural.lifeLesson.trim());
    el.verseLesson.textContent = kural.lifeLesson || "";

    el.verseAttribution.textContent = colId === "thiruvalluvar"
      ? `திட்டத் தொகுப்பு: ${kural.creatorAttribution || "சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா"}`
      : (kural.creatorAttribution || "சு. கோவிந்தராஜன் (Govindharaj) – தர்மபுரி, தமிழ்நாடு, இந்தியா");

    const isSaved = bookmarks.has(bookmarkKey(colId, kural.kuralNumber));
    el.verseBookmarkBtn.classList.toggle("bookmarked", isSaved);
    el.verseBookmarkBtn.textContent = isSaved ? "★ சேமித்தது" : "☆ சேமி";
    el.verseBookmarkBtn.setAttribute("aria-pressed", String(isSaved));
    el.verseBookmarkBtn.onclick = () => {
      const nowSaved = toggleBookmark(colId, kural.kuralNumber);
      el.verseBookmarkBtn.classList.toggle("bookmarked", nowSaved);
      el.verseBookmarkBtn.textContent = nowSaved ? "★ சேமித்தது" : "☆ சேமி";
      el.verseBookmarkBtn.setAttribute("aria-pressed", String(nowSaved));
    };

    el.verseCopyBtn.onclick = () => copyText(buildShareText(kural, colId, true), "திருக்குறள் உரை நகலெடுக்கப்பட்டது.");
    el.verseShareBtn.onclick = () => shareVerse(kural, colId);
    el.verseCopyLinkBtn.onclick = () => copyText(getVerseDirectUrl(colId, kural.kuralNumber), "நேரடி குறள் இணைப்பு நகலெடுக்கப்பட்டது.");
    if (el.verseWhatsappBtn) el.verseWhatsappBtn.onclick = () => shareVerseWhatsApp(kural, colId);
    if (el.verseFacebookBtn) el.verseFacebookBtn.onclick = () => shareVerseFacebook(kural, colId);
    if (el.verseInstagramBtn) el.verseInstagramBtn.onclick = () => shareVerseInstagram(kural, colId);
    if (el.verseXBtn) el.verseXBtn.onclick = () => shareVerseX(kural, colId);

    const hasPrev = data.byNumber.has(kural.kuralNumber - 1);
    const hasNext = data.byNumber.has(kural.kuralNumber + 1);
    el.versePrevLink.href = hasPrev ? `#verse/${colId}/${kural.kuralNumber - 1}` : `#verse/${colId}/${kural.kuralNumber}`;
    el.versePrevLink.setAttribute("aria-disabled", String(!hasPrev));
    el.verseNextLink.href = hasNext ? `#verse/${colId}/${kural.kuralNumber + 1}` : `#verse/${colId}/${kural.kuralNumber}`;
    el.verseNextLink.setAttribute("aria-disabled", String(!hasNext));

    document.title = `${meta.shortTitle} #${kural.kuralNumber} — காதல் திருக்குறள்`;
  }

  function parseRoute(hash) {
    const clean = (hash || "").replace(/^#/, "").trim();
    if (!clean || clean === "home") return { view: "home" };
    if (clean === "invite" || clean === "invite-friends-section") return { view: "invite" };
    if (clean === "qr" || clean === "qr-code" || clean === "qr-code-section") return { view: "qr" };
    if (clean === "search") return { view: "search" };
    if (clean === "bookmarks") return { view: "bookmarks" };
    let m = /^collection\/(thiruvalluvar|original)$/.exec(clean);
    if (m) return { view: "collection", colId: m[1] };
    m = /^verse\/(thiruvalluvar|original)\/(\d+)$/.exec(clean);
    if (m) return { view: "verse", colId: m[1], number: Number(m[2]) };
    if (clean === "thiruvalluvar" || clean === "original") return { view: "collection", colId: clean };
    return { view: "home" };
  }

  function navigateTo(hash) {
    if (window.location.hash === hash) {
      applyRoute();
    } else {
      window.location.hash = hash;
    }
  }

  function updateNavHighlight(route) {
    const activeKey = route.view === "collection" || route.view === "verse" ? route.colId : route.view;
    for (const link of el.navLinks) {
      link.classList.toggle("active", link.getAttribute("data-nav") === activeKey);
    }
  }

  function applyRoute() {
    currentRoute = parseRoute(window.location.hash);
    activeVerseContext = null;

    const showHome = currentRoute.view === "home" || currentRoute.view === "invite" || currentRoute.view === "qr";
    el.viewHome.hidden = !showHome;
    el.viewCollection.hidden = currentRoute.view !== "collection";
    el.viewSearch.hidden = currentRoute.view !== "search";
    el.viewBookmarks.hidden = currentRoute.view !== "bookmarks";
    el.viewVerse.hidden = currentRoute.view !== "verse";
    updateNavHighlight(currentRoute);

    if (showHome) {
      document.title = currentRoute.view === "invite"
        ? "நண்பர்களை அழைக்க — காதல் திருக்குறள்"
        : currentRoute.view === "qr"
          ? "QR Code — காதல் திருக்குறள்"
          : "காதல் திருக்குறள் — 2,660 திருக்குறள்கள் | கோவிந்தராஜ் – தர்மபுரி";
      renderHomeView();
      if (currentRoute.view === "invite" && el.inviteSection && typeof el.inviteSection.scrollIntoView === "function") {
        el.inviteSection.scrollIntoView({ behavior: "smooth", block: "start" });
        return;
      }
      if (currentRoute.view === "qr" && el.qrSection && typeof el.qrSection.scrollIntoView === "function") {
        el.qrSection.scrollIntoView({ behavior: "smooth", block: "start" });
        return;
      }
    } else if (currentRoute.view === "collection") {
      document.title = `${COLLECTIONS[currentRoute.colId].title} — காதல் திருக்குறள்`;
      renderCollectionView(currentRoute.colId);
    } else if (currentRoute.view === "search") {
      document.title = "தேடல் (2,660 குறள்கள்) — காதல் திருக்குறள்";
      renderSearchView();
    } else if (currentRoute.view === "bookmarks") {
      document.title = "புத்தகக்குறிகள் — காதல் திருக்குறள்";
      renderBookmarksView();
    } else if (currentRoute.view === "verse") {
      renderVerseView(currentRoute.colId, currentRoute.number);
    }

    if (window.scrollTo) window.scrollTo({ top: 0, behavior: "instant" });
  }

  function wireEvents() {
    el.homeSearchForm.addEventListener("submit", (e) => {
      e.preventDefault();
      globalQuery = el.homeSearchInput.value.trim();
      searchScope = "all";
      searchPage = 1;
      navigateTo("#search");
    });

    el.homeRandomBtn.addEventListener("click", () => {
      const cols = ["thiruvalluvar", "original"].filter((c) => store[c].items.length > 0);
      if (cols.length === 0) return;
      const colId = cols[Math.floor(Math.random() * cols.length)];
      const item = store[colId].items[Math.floor(Math.random() * store[colId].items.length)];
      navigateTo(`#verse/${colId}/${item.kuralNumber}`);
    });

    el.copySiteLinkBtn.addEventListener("click", () => {
      copyText(getSiteRootUrl(), "இணையதள முகவரி நகலெடுக்கப்பட்டது.");
    });

    if (el.inviteCopyLinkBtn) {
      el.inviteCopyLinkBtn.addEventListener("click", () => {
        copyText(getSiteRootUrl(), "இணையதள முகவரி நகலெடுக்கப்பட்டது.");
      });
    }

    if (el.inviteCopyTextBtn) {
      el.inviteCopyTextBtn.addEventListener("click", () => {
        copyText(buildInviteMessage(true), "அழைப்புச் செய்தி நகலெடுக்கப்பட்டது.");
      });
    }

    if (el.inviteShareBtn) {
      el.inviteShareBtn.addEventListener("click", () => {
        shareOfficialWebsite();
      });
    }

    if (el.qrDownloadBtn) {
      el.qrDownloadBtn.addEventListener("click", () => {
        showToast("QR Code பதிவிறக்கம் தொடங்கப்பட்டது.");
      });
    }

    if (el.qrShareBtn) {
      el.qrShareBtn.addEventListener("click", () => {
        shareOfficialWebsite();
      });
    }

    if (el.qrCopyUrlBtn) {
      el.qrCopyUrlBtn.addEventListener("click", () => {
        copyText(getSiteRootUrl(), "இணையதள முகவரி நகலெடுக்கப்பட்டது.");
      });
    }

    if (el.qrPrintBtn) {
      el.qrPrintBtn.addEventListener("click", printQrPoster);
    }

    if (el.inviteWhatsappBtn) {
      el.inviteWhatsappBtn.addEventListener("click", () => {
        openExternalShareUrl(getWhatsAppShareUrl(buildInviteMessage(true)));
      });
    }

    if (el.inviteFacebookBtn) {
      el.inviteFacebookBtn.addEventListener("click", () => {
        openExternalShareUrl(getFacebookShareUrl(getSiteRootUrl(), buildInviteMessage(false)));
      });
    }

    if (el.inviteInstagramBtn) {
      el.inviteInstagramBtn.addEventListener("click", () => {
        shareForInstagram({
          title: "காதல் திருக்குறள் — 2,660 திருக்குறள்கள்",
          text: buildInviteMessage(false),
          url: getSiteRootUrl(),
          fallbackText: buildInviteMessage(true)
        });
      });
    }

    if (el.inviteXBtn) {
      el.inviteXBtn.addEventListener("click", () => {
        const shortInvite = "காதல் திருக்குறள் — திருவள்ளுவர் (1,330) & நம்முடைய காதல் திருக்குறள் (1,330) — மொத்தம் 2,660 குறள்கள்! படைப்பாளர்: சு. கோவிந்தராஜன் (Govindharaj)";
        openExternalShareUrl(getXShareUrl(shortInvite, getSiteRootUrl()));
      });
    }

    el.colSearchInput.addEventListener("input", (e) => {
      if (currentRoute.view !== "collection") return;
      colState[currentRoute.colId].query = e.target.value;
      colState[currentRoute.colId].page = 1;
      renderCollectionView(currentRoute.colId);
    });

    el.colClearSearch.addEventListener("click", () => {
      if (currentRoute.view !== "collection") return;
      colState[currentRoute.colId].query = "";
      colState[currentRoute.colId].page = 1;
      renderCollectionView(currentRoute.colId);
      el.colSearchInput.focus();
    });

    el.colChapterSelect.addEventListener("change", (e) => {
      if (currentRoute.view !== "collection") return;
      colState[currentRoute.colId].chapter = e.target.value;
      colState[currentRoute.colId].page = 1;
      renderCollectionView(currentRoute.colId);
    });

    el.colJumpForm.addEventListener("submit", (e) => {
      e.preventDefault();
      if (currentRoute.view !== "collection") return;
      const n = Number(el.colJumpInput.value);
      if (Number.isInteger(n) && store[currentRoute.colId].byNumber.has(n)) {
        el.colJumpInput.value = "";
        navigateTo(`#verse/${currentRoute.colId}/${n}`);
      } else {
        showToast("1 முதல் 1330 வரையிலான சரியான குறள் எண்ணை உள்ளிடவும்.");
      }
    });

    el.colPrevPage.addEventListener("click", () => {
      if (currentRoute.view !== "collection") return;
      if (colState[currentRoute.colId].page > 1) {
        colState[currentRoute.colId].page -= 1;
        renderCollectionView(currentRoute.colId);
        window.scrollTo({ top: 0, behavior: "smooth" });
      }
    });

    el.colNextPage.addEventListener("click", () => {
      if (currentRoute.view !== "collection") return;
      colState[currentRoute.colId].page += 1;
      renderCollectionView(currentRoute.colId);
      window.scrollTo({ top: 0, behavior: "smooth" });
    });

    el.globalSearchInput.addEventListener("input", (e) => {
      globalQuery = e.target.value;
      searchPage = 1;
      renderSearchView();
    });

    el.globalClearSearch.addEventListener("click", () => {
      globalQuery = "";
      searchPage = 1;
      renderSearchView();
      el.globalSearchInput.focus();
    });

    for (const btn of el.searchScopeButtons) {
      btn.addEventListener("click", () => {
        searchScope = btn.getAttribute("data-search-scope") || "all";
        searchPage = 1;
        renderSearchView();
      });
    }

    el.searchPrevPage.addEventListener("click", () => {
      if (searchPage > 1) {
        searchPage -= 1;
        renderSearchView();
        window.scrollTo({ top: 0, behavior: "smooth" });
      }
    });

    el.searchNextPage.addEventListener("click", () => {
      searchPage += 1;
      renderSearchView();
      window.scrollTo({ top: 0, behavior: "smooth" });
    });

    el.clearBookmarksBtn.addEventListener("click", () => {
      bookmarks.clear();
      saveBookmarks();
      renderBookmarksView();
      showToast("அனைத்துப் புத்தகக்குறிகளும் நீக்கப்பட்டன.");
    });

    document.addEventListener("keydown", (e) => {
      if (!activeVerseContext || currentRoute.view !== "verse") return;
      const tag = (e.target && e.target.tagName) ? e.target.tagName.toLowerCase() : "";
      if (tag === "input" || tag === "textarea" || tag === "select") return;
      const { colId, kuralNumber } = activeVerseContext;
      if (e.key === "ArrowLeft" && store[colId].byNumber.has(kuralNumber - 1)) {
        navigateTo(`#verse/${colId}/${kuralNumber - 1}`);
      } else if (e.key === "ArrowRight" && store[colId].byNumber.has(kuralNumber + 1)) {
        navigateTo(`#verse/${colId}/${kuralNumber + 1}`);
      }
    });

    window.addEventListener("hashchange", applyRoute);
  }

  async function loadDataset(colId) {
    const meta = COLLECTIONS[colId];
    const res = await fetch(meta.dataUrl, { cache: "no-cache" });
    if (!res.ok) throw new Error(`HTTP ${res.status} loading ${meta.dataUrl}`);
    const raw = await res.json();
    if (!Array.isArray(raw) || raw.length === 0) throw new Error(`Invalid dataset: ${meta.dataUrl}`);
    const sorted = raw.slice().sort((a, b) => Number(a.kuralNumber) - Number(b.kuralNumber));
    store[colId].items = sorted;
    store[colId].byNumber = new Map(sorted.map((k) => [Number(k.kuralNumber), k]));
    store[colId].loaded = true;
    store[colId].error = null;
  }

  async function init() {
    updateBookmarkBadge();
    wireEvents();

    const settled = await Promise.allSettled([
      loadDataset("thiruvalluvar"),
      loadDataset("original")
    ]);

    if (settled[0].status === "rejected") {
      store.thiruvalluvar.error = settled[0].reason;
      console.error("Traditional Thirukkural load failed:", settled[0].reason);
    }
    if (settled[1].status === "rejected") {
      store.original.error = settled[1].reason;
      console.error("Original Kaadhal Thirukkural load failed:", settled[1].reason);
    }

    if (store.thiruvalluvar.loaded && store.original.loaded) {
      el.globalStatus.hidden = true;
    } else if (!store.thiruvalluvar.loaded && !store.original.loaded) {
      el.globalStatus.classList.add("error");
      el.globalStatus.textContent = "திருக்குறள் தரவுக்கோப்புகளை (data/*.json) ஏற்ற முடியவில்லை. HTTPS அல்லது உள்ளூர் HTTP சேவையகம் மூலம் திறக்கவும்.";
      el.globalStatus.hidden = false;
    } else {
      el.globalStatus.classList.add("error");
      el.globalStatus.textContent = "ஒரு தொகுப்பு மட்டும் ஏற்றப்பட்டுள்ளது. மற்றொரு தொகுப்பை ஏற்றப் பக்கத்தைப் புதுப்பிக்கவும்.";
      el.globalStatus.hidden = false;
    }

    applyQueryDeepLink();
    applyRoute();
  }

  function applyQueryDeepLink() {
    const cleanHash = (window.location.hash || "").replace(/^#/, "").trim();
    if (cleanHash && cleanHash !== "home") return;
    try {
      const params = new URLSearchParams(window.location.search || "");
      const colRaw = (params.get("col") || params.get("collection") || "").trim();
      const numRaw = (params.get("kural") || params.get("verse") || "").trim();
      const colId = (colRaw === "thiruvalluvar" || colRaw === "original") ? colRaw : null;
      if (colId && /^\d+$/.test(numRaw)) {
        const num = Number(numRaw);
        if (store[colId].byNumber.has(num)) {
          window.location.hash = `#verse/${colId}/${num}`;
        }
      } else if (colId) {
        window.location.hash = `#collection/${colId}`;
      }
    } catch {
      // Ignore malformed query strings
    }
  }

  init();
})();
