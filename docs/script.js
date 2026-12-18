(function () {
  "use strict";
  var REPO = "andrew1284prod/andrew-bridge";
  var API = "https://api.github.com/repos/" + REPO;

  /* ---------- language (English first, Russian second) ---------- */
  var lang = localStorage.getItem("ab-lang") || "en";
  var langToggle = document.getElementById("langToggle");

  function heroLabel() {
    var el = document.getElementById("heroDownloadLabel");
    if (!el) return;
    var isAndroid = document.body.dataset.detectedPlatform === "android";
    if (isAndroid) {
      el.textContent = lang === "ru" ? "Скачать для Android" : "Download for Android";
    } else {
      el.textContent = lang === "ru" ? "Скачать для Linux-ПК" : "Download for Linux PC";
    }
  }

  function applyLang() {
    document.documentElement.lang = lang;
    document.querySelectorAll("[data-en]").forEach(function (el) {
      var value = lang === "ru" ? el.dataset.ru : el.dataset.en;
      if (value) el.textContent = value;
    });
    if (langToggle) langToggle.textContent = lang === "ru" ? "EN" : "RU";
    heroLabel();
  }

  if (langToggle) {
    langToggle.addEventListener("click", function () {
      lang = lang === "ru" ? "en" : "ru";
      localStorage.setItem("ab-lang", lang);
      applyLang();
    });
  }

  /* ---------- theme ---------- */
  var savedTheme = localStorage.getItem("ab-theme");
  if (savedTheme) {
    document.documentElement.dataset.theme = savedTheme;
  } else if (window.matchMedia("(prefers-color-scheme: light)").matches) {
    document.documentElement.dataset.theme = "light";
  }
  var themeToggle = document.getElementById("themeToggle");
  if (themeToggle) {
    themeToggle.addEventListener("click", function () {
      var next = document.documentElement.dataset.theme === "light" ? "dark" : "light";
      document.documentElement.dataset.theme = next;
      localStorage.setItem("ab-theme", next);
    });
  }

  /* ---------- platform tabs + auto-detect ---------- */
  var tabs = document.querySelectorAll(".tab[data-platform]");
  function selectPlatform(platform) {
    document.body.dataset.detectedPlatform = platform;
    tabs.forEach(function (tab) {
      var active = tab.dataset.platform === platform;
      tab.classList.toggle("active", active);
      tab.setAttribute("aria-selected", active ? "true" : "false");
    });
    var pcPanel = document.getElementById("dl-pc");
    var androidPanel = document.getElementById("dl-android");
    if (pcPanel) pcPanel.classList.toggle("hidden", platform !== "pc");
    if (androidPanel) androidPanel.classList.toggle("hidden", platform !== "android");
    heroLabel();
  }
  tabs.forEach(function (tab) {
    tab.addEventListener("click", function () { selectPlatform(tab.dataset.platform); });
  });
  var ua = navigator.userAgent || "";
  selectPlatform(/Android/i.test(ua) ? "android" : "pc");

  /* ---------- live release data ---------- */
  function formatMb(bytes) {
    if (!bytes) return "";
    return "≈" + Math.round(bytes / 1000000) + " MB";
  }
  function formatCompact(n) {
    return new Intl.NumberFormat("en", { notation: "compact", maximumFractionDigits: 1 }).format(n);
  }

  fetch(API + "/releases/latest", { headers: { Accept: "application/vnd.github+json" } })
    .then(function (r) { if (!r.ok) throw new Error("HTTP " + r.status); return r.json(); })
    .then(function (rel) {
      var tag = rel.tag_name || "";
      document.querySelectorAll("[data-release-tag]").forEach(function (el) { el.textContent = rel.name || tag; });
      document.querySelectorAll("[data-release-date]").forEach(function (el) {
        el.textContent = (rel.published_at || "").slice(0, 10);
      });
      (rel.assets || []).forEach(function (asset) {
        if (/\.apk$/i.test(asset.name)) {
          var androidBtn = document.getElementById("dlAndroidBtn");
          if (androidBtn) androidBtn.href = asset.browser_download_url;
          document.querySelectorAll("[data-size-android]").forEach(function (el) { el.textContent = formatMb(asset.size); });
        }
        if (/\.AppImage$/i.test(asset.name)) {
          var pcBtn = document.getElementById("dlPcBtn");
          if (pcBtn) pcBtn.href = asset.browser_download_url;
          document.querySelectorAll("[data-size-pc]").forEach(function (el) { el.textContent = formatMb(asset.size); });
        }
      });
      var hero = document.getElementById("heroDownload");
      if (hero) {
        var platformBtn = document.getElementById(document.body.dataset.detectedPlatform === "android" ? "dlAndroidBtn" : "dlPcBtn");
        if (platformBtn) hero.href = platformBtn.href;
      }
    })
    .catch(function () { /* static fallback links in the markup stay in place */ });

  /* ---------- live repo stats ---------- */
  fetch(API, { headers: { Accept: "application/vnd.github+json" } })
    .then(function (r) { if (!r.ok) throw new Error("HTTP " + r.status); return r.json(); })
    .then(function (repo) {
      var stars = document.getElementById("statStars");
      var forks = document.getElementById("statForks");
      var issues = document.getElementById("statIssues");
      if (stars) stars.textContent = formatCompact(repo.stargazers_count || 0);
      if (forks) forks.textContent = formatCompact(repo.forks_count || 0);
      if (issues) issues.textContent = formatCompact(repo.open_issues_count || 0);
    })
    .catch(function () {});

  fetch(API + "/releases?per_page=100", { headers: { Accept: "application/vnd.github+json" } })
    .then(function (r) { if (!r.ok) throw new Error("HTTP " + r.status); return r.json(); })
    .then(function (releases) {
      var total = 0;
      (releases || []).forEach(function (rel) {
        (rel.assets || []).forEach(function (asset) { total += asset.download_count || 0; });
      });
      var el = document.getElementById("statDownloads");
      if (el) el.textContent = formatCompact(total);
    })
    .catch(function () {});

  /* ---------- scroll reveal ---------- */
  if ("IntersectionObserver" in window) {
    var observer = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          entry.target.classList.add("visible");
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.12 });
    document.querySelectorAll(".reveal").forEach(function (el) { observer.observe(el); });
  } else {
    document.querySelectorAll(".reveal").forEach(function (el) { el.classList.add("visible"); });
  }

  applyLang();
})();
