/**
 * السبحة الرقمية الحديثة - Subhah PWA Logic
 * Counter, groups (preset / custom / free mode / single library dhikr),
 * group editor, library, statistics, settings, backup and PWA glue.
 */
(() => {
  'use strict';

  // ==========================================
  // CONSTANTS
  // ==========================================
  const FREE_MODE_ID = 'preset_free_mode';
  const LIB_PREFIX = 'lib:';
  const DEFAULT_GROUP_ID = 'preset_post_prayer';
  const RING_CIRCUMFERENCE = 2 * Math.PI * 110;
  const AUTO_ADVANCE_DELAY_MS = 600;
  const MODAL_CLICK_GUARD_MS = 450;
  const MAX_TARGET = 99999;
  const HISTORY_DAYS_KEPT = 400;
  const SCHEMA_VERSION = 2;
  const DEFAULT_VIRTUE = 'لا يزال لسانك رطباً من ذكر الله.';

  const THEMES = ['emerald', 'midnight', 'sapphire', 'amber', 'light'];
  const THEME_COLORS = {
    emerald: '#064e3b',
    midnight: '#23114d',
    sapphire: '#0a2540',
    amber: '#3b1c08',
    light: '#ecfdf5'
  };
  const VIB_INTENSITIES = ['light', 'medium', 'strong', 'double'];
  const CLICK_SOUNDS = ['wood', 'crystal', 'metal', 'beep'];
  const COMPLETION_SOUNDS = ['bell', 'fanfare', 'harp', 'bowl', 'knock', 'silent'];
  const NUMERALS = ['latn', 'arab'];

  const KEYS = {
    schema: 'subha_schema',
    vibration: 'subha_vibration',
    vibIntensity: 'subha_vib_intensity',
    sound: 'subha_sound',
    soundPreset: 'subha_sound_preset',
    completionPreset: 'subha_completion_preset',
    autoAdvance: 'subha_auto_advance',
    keepAwake: 'subha_keep_awake',
    theme: 'subha_theme',
    numerals: 'subha_numerals',
    freeTarget: 'subha_free_target',
    customLibrary: 'subha_custom_library',
    customGroups: 'subha_custom_groups',
    activeGroup: 'subha_active_group',
    activeIndex: 'subha_active_dhikr_idx',
    currentCount: 'subha_current_count',
    history: 'subha_history',
    totalCount: 'subha_total_count',
    streak: 'subha_streak',
    bestStreak: 'subha_best_streak',
    lastCountDate: 'subha_last_count_date'
  };

  const FREE_MODE_ITEM = {
    id: 'free_dhikr',
    text: 'اذكر الله بما شئت',
    category: 'سبحة حرة',
    virtue: 'اذكر الله بما يفتح به عليك من التسابيح والأدعية.'
  };

  // ==========================================
  // SMALL UTILITIES
  // ==========================================
  const $ = (id) => document.getElementById(id);

  const storage = {
    get(key, fallback = null) {
      try {
        const value = localStorage.getItem(key);
        return value === null ? fallback : value;
      } catch (e) {
        return fallback;
      }
    },
    getJSON(key, fallback) {
      const raw = this.get(key);
      if (raw === null) return fallback;
      try {
        const value = JSON.parse(raw);
        return value === null || value === undefined ? fallback : value;
      } catch (e) {
        console.warn(`Corrupt value for ${key}, using default`);
        return fallback;
      }
    },
    getInt(key, fallback) {
      const n = parseInt(this.get(key), 10);
      return Number.isFinite(n) ? n : fallback;
    },
    getBool(key, fallback) {
      const value = this.getJSON(key, fallback);
      return typeof value === 'boolean' ? value : fallback;
    },
    set(key, value) {
      try {
        localStorage.setItem(key, String(value));
      } catch (e) {
        console.warn('Storage write failed', key, e);
      }
    },
    setJSON(key, value) {
      this.set(key, JSON.stringify(value));
    },
    remove(key) {
      try {
        localStorage.removeItem(key);
      } catch (e) { /* ignore */ }
    }
  };

  const oneOf = (value, allowed, fallback) => (allowed.includes(value) ? value : fallback);

  function sanitizeTarget(value, fallback = 33) {
    const n = parseInt(value, 10);
    if (!Number.isFinite(n) || n < 1) return fallback;
    return Math.min(n, MAX_TARGET);
  }

  /** Local calendar date as YYYY-MM-DD (not UTC, so the day flips at local midnight). */
  function dateKey(date = new Date()) {
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, '0');
    const d = String(date.getDate()).padStart(2, '0');
    return `${y}-${m}-${d}`;
  }

  function keyToUTC(key) {
    const [y, m, d] = key.split('-').map(Number);
    return Date.UTC(y, m - 1, d);
  }

  /** Whole calendar days from key a to key b. */
  function daysBetween(a, b) {
    return Math.round((keyToUTC(b) - keyToUTC(a)) / 86400000);
  }

  function shiftDateKey(key, days) {
    const date = new Date(keyToUTC(key) + days * 86400000);
    return `${date.getUTCFullYear()}-${String(date.getUTCMonth() + 1).padStart(2, '0')}-${String(date.getUTCDate()).padStart(2, '0')}`;
  }

  /** Strip harakat/tatweel and unify letter variants so search ignores diacritics. */
  function normalizeArabic(str) {
    return String(str || '')
      .replace(/[ؐ-ًؚ-ٰٟۖ-ۭـ]/g, '')
      .replace(/[أإآٱ]/g, 'ا')
      .replace(/ى/g, 'ي')
      .replace(/ة/g, 'ه')
      .replace(/ؤ/g, 'و')
      .replace(/ئ/g, 'ي')
      .replace(/\s+/g, ' ')
      .toLowerCase()
      .trim();
  }

  function firstGrapheme(str) {
    const s = String(str || '').trim();
    if (!s) return '';
    if (typeof Intl !== 'undefined' && Intl.Segmenter) {
      const first = new Intl.Segmenter().segment(s)[Symbol.iterator]().next();
      return first.done ? '' : first.value.segment;
    }
    return Array.from(s)[0];
  }

  function truncate(str, max) {
    const chars = Array.from(String(str || ''));
    return chars.length > max ? `${chars.slice(0, max).join('')}…` : chars.join('');
  }

  function uid(prefix) {
    return `${prefix}_${Date.now().toString(36)}${Math.random().toString(36).slice(2, 6)}`;
  }

  /** Tiny DOM builder. Children that are strings become text nodes (never parsed as HTML). */
  function h(tag, attrs = {}, ...children) {
    const node = document.createElement(tag);
    for (const [key, value] of Object.entries(attrs)) {
      if (value === null || value === undefined || value === false) continue;
      if (key === 'class') node.className = value;
      else if (key === 'text') node.textContent = value;
      else if (key.startsWith('on') && typeof value === 'function') node.addEventListener(key.slice(2), value);
      else if (key === 'dataset') Object.assign(node.dataset, value);
      else node.setAttribute(key, value === true ? '' : value);
    }
    for (const child of children.flat()) {
      if (child === null || child === undefined || child === false) continue;
      node.append(child instanceof Node ? child : document.createTextNode(String(child)));
    }
    return node;
  }

  function setText(node, value) {
    if (node && node.textContent !== value) node.textContent = value;
  }

  // ==========================================
  // DATA MIGRATION (v1 -> v2)
  // ==========================================
  function migrateStorage() {
    if (storage.getInt(KEYS.schema, 1) >= SCHEMA_VERSION) return;

    // v1 tracked the last *app open* date (in UTC) and bumped the streak on open.
    // v2 tracks per-day history and the last day the user actually counted.
    const oldDate = storage.get('subha_last_date');
    const oldToday = storage.getInt('subha_today_count', 0);
    const oldStreak = storage.getInt(KEYS.streak, 0);
    const history = storage.getJSON(KEYS.history, {});
    if (oldDate && /^\d{4}-\d{2}-\d{2}$/.test(oldDate)) {
      if (oldToday > 0) {
        history[oldDate] = (history[oldDate] || 0) + oldToday;
        storage.set(KEYS.lastCountDate, oldDate);
        storage.set(KEYS.streak, Math.max(1, oldStreak));
      } else if (oldStreak > 1) {
        storage.set(KEYS.lastCountDate, shiftDateKey(oldDate, -1));
        storage.set(KEYS.streak, oldStreak - 1);
      } else {
        storage.set(KEYS.streak, 0);
      }
      storage.set(KEYS.bestStreak, Math.max(oldStreak, storage.getInt(KEYS.bestStreak, 0)));
    }
    storage.setJSON(KEYS.history, history);
    storage.remove('subha_last_date');
    storage.remove('subha_today_count');

    // v1's library "start now" button silently added a `temp_…` group every time.
    const groups = storage.getJSON(KEYS.customGroups, []);
    let activeId = storage.get(KEYS.activeGroup);
    const kept = Array.isArray(groups) ? groups.filter((g) => {
      if (g && typeof g.id === 'string' && g.id.startsWith('temp_')) {
        if (g.id === activeId && g.items && g.items[0]) activeId = LIB_PREFIX + g.items[0].id;
        return false;
      }
      return true;
    }) : [];

    // Copies of the old morning/evening presets pointed "سبحان الله وبحمده" at the
    // two-phrase dhikr; re-point them at the correct single-phrase entry.
    const singlePhrase = normalizeArabic('سُبْحَانَ اللَّهِ وَبِحَمْدِهِ');
    kept.forEach((g) => (g.items || []).forEach((item) => {
      if (item && item.id === 'subhanallah_wabihamdihi' && normalizeArabic(item.text) === singlePhrase) {
        item.id = 'subhanallah_wabihamdih';
      }
    }));

    storage.setJSON(KEYS.customGroups, kept);
    if (activeId) storage.set(KEYS.activeGroup, activeId);
    storage.set(KEYS.schema, SCHEMA_VERSION);
  }

  function sanitizeCustomGroups(groups) {
    if (!Array.isArray(groups)) return [];
    return groups
      .filter((g) => g && typeof g.id === 'string' && Array.isArray(g.items))
      .map((g) => ({
        id: g.id,
        title: String(g.title || 'مجموعة بدون اسم'),
        icon: String(g.icon || '📿'),
        isPreset: false,
        items: g.items
          .filter((i) => i && typeof i.id === 'string')
          .map((i) => ({ id: i.id, text: String(i.text || ''), target: sanitizeTarget(i.target) }))
      }))
      .filter((g) => g.items.length > 0);
  }

  function sanitizeCustomLibrary(items) {
    if (!Array.isArray(items)) return [];
    return items
      .filter((i) => i && typeof i.id === 'string' && typeof i.text === 'string' && i.text.trim())
      .map((i) => ({
        id: i.id,
        text: i.text,
        category: String(i.category || 'أذكار'),
        virtue: String(i.virtue || ''),
        defaultTarget: sanitizeTarget(i.defaultTarget),
        isCustom: true
      }));
  }

  // ==========================================
  // STATE
  // ==========================================
  migrateStorage();

  const state = {
    // Settings
    vibrationEnabled: storage.getBool(KEYS.vibration, true),
    vibrationIntensity: oneOf(storage.get(KEYS.vibIntensity), VIB_INTENSITIES, 'medium'),
    soundEnabled: storage.getBool(KEYS.sound, true),
    soundPreset: oneOf(storage.get(KEYS.soundPreset), CLICK_SOUNDS, 'wood'),
    completionSoundPreset: oneOf(storage.get(KEYS.completionPreset), COMPLETION_SOUNDS, 'bell'),
    autoAdvance: storage.getBool(KEYS.autoAdvance, true),
    keepAwake: storage.getBool(KEYS.keepAwake, false),
    theme: oneOf(storage.get(KEYS.theme), THEMES, 'emerald'),
    numerals: oneOf(storage.get(KEYS.numerals), NUMERALS, 'latn'),
    freeModeTarget: Math.max(0, Math.min(MAX_TARGET, storage.getInt(KEYS.freeTarget, 33))),

    // Content
    userCustomAthkar: sanitizeCustomLibrary(storage.getJSON(KEYS.customLibrary, [])),
    customGroups: sanitizeCustomGroups(storage.getJSON(KEYS.customGroups, [])),

    // Active counter
    activeGroupId: storage.get(KEYS.activeGroup, DEFAULT_GROUP_ID),
    activeDhikrIndex: Math.max(0, storage.getInt(KEYS.activeIndex, 0)),
    currentCount: Math.max(0, storage.getInt(KEYS.currentCount, 0)),

    // Stats
    history: storage.getJSON(KEYS.history, {}),
    totalCount: Math.max(0, storage.getInt(KEYS.totalCount, 0)),
    streak: Math.max(0, storage.getInt(KEYS.streak, 0)),
    bestStreak: Math.max(0, storage.getInt(KEYS.bestStreak, 0)),
    lastCountDate: storage.get(KEYS.lastCountDate),

    // Transient
    activeTab: 'tab-counter',
    advanceTimer: null,
    editor: { groupId: null, items: [], filter: '' },
    deferredInstallPrompt: null
  };

  if (typeof state.history !== 'object' || Array.isArray(state.history)) state.history = {};
  pruneHistory();

  // ==========================================
  // PERSISTENCE
  // ==========================================
  function saveSettings() {
    storage.setJSON(KEYS.vibration, state.vibrationEnabled);
    storage.set(KEYS.vibIntensity, state.vibrationIntensity);
    storage.setJSON(KEYS.sound, state.soundEnabled);
    storage.set(KEYS.soundPreset, state.soundPreset);
    storage.set(KEYS.completionPreset, state.completionSoundPreset);
    storage.setJSON(KEYS.autoAdvance, state.autoAdvance);
    storage.setJSON(KEYS.keepAwake, state.keepAwake);
    storage.set(KEYS.theme, state.theme);
    storage.set(KEYS.numerals, state.numerals);
    storage.set(KEYS.freeTarget, state.freeModeTarget);
  }

  function saveStats() {
    storage.setJSON(KEYS.history, state.history);
    storage.set(KEYS.totalCount, state.totalCount);
    storage.set(KEYS.streak, state.streak);
    storage.set(KEYS.bestStreak, state.bestStreak);
    if (state.lastCountDate) storage.set(KEYS.lastCountDate, state.lastCountDate);
    else storage.remove(KEYS.lastCountDate);
  }

  function saveActiveState() {
    storage.set(KEYS.activeGroup, state.activeGroupId);
    storage.set(KEYS.activeIndex, state.activeDhikrIndex);
    storage.set(KEYS.currentCount, state.currentCount);
  }

  const saveCustomGroups = () => storage.setJSON(KEYS.customGroups, state.customGroups);
  const saveUserCustomAthkar = () => storage.setJSON(
    KEYS.customLibrary,
    state.userCustomAthkar.map(({ isCustom, ...rest }) => rest)
  );

  // ==========================================
  // NUMBER FORMATTING
  // ==========================================
  let plainFormatter;
  let groupedFormatter;

  function updateFormatters() {
    const locale = state.numerals === 'arab' ? 'ar-EG-u-nu-arab' : 'en-US';
    plainFormatter = new Intl.NumberFormat(locale, { useGrouping: false });
    groupedFormatter = new Intl.NumberFormat(locale);
  }
  updateFormatters();

  const fmt = (n) => plainFormatter.format(n);
  const fmtGrouped = (n) => groupedFormatter.format(n);

  /** Arabic count phrase for athkar: ذكر واحد / ذكران / 3 أذكار / 11 ذكراً */
  function athkarCountLabel(n) {
    if (n === 1) return 'ذكر واحد';
    if (n === 2) return 'ذكران';
    if (n >= 3 && n <= 10) return `${fmt(n)} أذكار`;
    return `${fmt(n)} ذكراً`;
  }

  // ==========================================
  // LIBRARY & GROUP RESOLUTION
  // ==========================================
  function getFullLibrary() {
    return [...ATHKAR_LIBRARY, ...state.userCustomAthkar];
  }

  function findLibraryItem(id) {
    return ATHKAR_LIBRARY.find((i) => i.id === id) || state.userCustomAthkar.find((i) => i.id === id) || null;
  }

  /** Merge a group item ({id, target, text?}) with its library entry for display. */
  function resolveItem(item) {
    const lib = findLibraryItem(item.id);
    return {
      id: item.id,
      text: (lib && lib.text) || item.text || '',
      title: (lib && lib.title) || '',
      category: (lib && lib.category) || item.category || 'أذكار',
      virtue: (lib && lib.virtue) || item.virtue || DEFAULT_VIRTUE,
      target: sanitizeTarget(item.target, (lib && lib.defaultTarget) || 33)
    };
  }

  function getGroup(id) {
    if (id === FREE_MODE_ID) {
      return {
        id: FREE_MODE_ID,
        title: 'السبحة الحرة',
        icon: '⚡️',
        isFreeMode: true,
        items: [{ ...FREE_MODE_ITEM, target: state.freeModeTarget }]
      };
    }
    if (typeof id === 'string' && id.startsWith(LIB_PREFIX)) {
      const lib = findLibraryItem(id.slice(LIB_PREFIX.length));
      if (!lib) return null;
      return {
        id,
        title: lib.title || lib.category || 'ذكر من المكتبة',
        icon: '📿',
        isLibrarySingle: true,
        items: [{ id: lib.id, text: lib.text, target: lib.defaultTarget || 33 }]
      };
    }
    return PRESET_GROUPS.find((g) => g.id === id) || state.customGroups.find((g) => g.id === id) || null;
  }

  function getActiveGroup() {
    let group = getGroup(state.activeGroupId);
    if (!group || !group.items || group.items.length === 0) {
      state.activeGroupId = DEFAULT_GROUP_ID;
      state.activeDhikrIndex = 0;
      state.currentCount = 0;
      saveActiveState();
      group = getGroup(DEFAULT_GROUP_ID);
    }
    if (state.activeDhikrIndex > group.items.length - 1) {
      state.activeDhikrIndex = group.items.length - 1;
    }
    return group;
  }

  function getActiveDhikrItem(group = getActiveGroup()) {
    if (group.isFreeMode) return { ...FREE_MODE_ITEM, target: state.freeModeTarget };
    return resolveItem(group.items[state.activeDhikrIndex]);
  }

  function getCurrentTarget(group = getActiveGroup()) {
    return group.isFreeMode ? state.freeModeTarget : getActiveDhikrItem(group).target;
  }

  // ==========================================
  // STATISTICS
  // ==========================================
  function pruneHistory() {
    const keys = Object.keys(state.history).filter((k) => /^\d{4}-\d{2}-\d{2}$/.test(k)).sort();
    const clean = {};
    keys.slice(-HISTORY_DAYS_KEPT).forEach((k) => {
      const v = parseInt(state.history[k], 10);
      if (v > 0) clean[k] = v;
    });
    state.history = clean;
  }

  function recordCount(delta) {
    const today = dateKey();
    if (delta > 0 && state.lastCountDate !== today) {
      const gap = state.lastCountDate ? daysBetween(state.lastCountDate, today) : Infinity;
      state.streak = gap === 1 ? state.streak + 1 : 1;
      state.lastCountDate = today;
      state.bestStreak = Math.max(state.bestStreak, state.streak);
    }
    const next = Math.max(0, (state.history[today] || 0) + delta);
    if (next > 0) state.history[today] = next;
    else delete state.history[today];
    state.totalCount = Math.max(0, state.totalCount + delta);
    saveStats();
  }

  function getTodayCount() {
    return state.history[dateKey()] || 0;
  }

  /** Streak is only "alive" if the user counted today or yesterday. */
  function getDisplayStreak() {
    if (!state.lastCountDate) return 0;
    return daysBetween(state.lastCountDate, dateKey()) <= 1 ? state.streak : 0;
  }

  // ==========================================
  // AUDIO
  // ==========================================
  let audioCtx = null;

  function getAudioContext() {
    if (!audioCtx) {
      const Ctx = window.AudioContext || window.webkitAudioContext;
      if (!Ctx) return null;
      audioCtx = new Ctx();
    }
    if (audioCtx.state === 'suspended') audioCtx.resume();
    return audioCtx;
  }

  /** Schedule one oscillator "note" with an exponential decay envelope. */
  function playTone(ctx, { type = 'sine', freq, freqEnd, gain, start = 0, duration }) {
    const t0 = ctx.currentTime + start;
    const osc = ctx.createOscillator();
    const amp = ctx.createGain();
    osc.type = type;
    osc.frequency.setValueAtTime(freq, t0);
    if (freqEnd) osc.frequency.exponentialRampToValueAtTime(freqEnd, t0 + duration);
    amp.gain.setValueAtTime(gain, t0);
    amp.gain.exponentialRampToValueAtTime(0.001, t0 + duration);
    osc.connect(amp);
    amp.connect(ctx.destination);
    osc.start(t0);
    osc.stop(t0 + duration + 0.01);
  }

  const CLICK_SOUND_DEFS = {
    wood: { type: 'sine', freq: 450, freqEnd: 120, gain: 0.18, duration: 0.04 },
    crystal: { type: 'triangle', freq: 1200, freqEnd: 600, gain: 0.2, duration: 0.05 },
    metal: { type: 'sawtooth', freq: 800, freqEnd: 250, gain: 0.12, duration: 0.04 },
    beep: { type: 'sine', freq: 880, gain: 0.1, duration: 0.03 }
  };

  const arpeggio = (type, notes, step, gain, duration) =>
    notes.map((freq, i) => ({ type, freq, gain, start: i * step, duration }));

  const COMPLETION_SOUND_DEFS = {
    bell: arpeggio('triangle', [523.25, 659.25, 783.99, 1046.5], 0.1, 0.25, 0.6),
    fanfare: arpeggio('triangle', [523.25, 698.46, 783.99, 1046.5, 1318.51], 0.09, 0.28, 0.7),
    harp: arpeggio('sine', [440, 554.37, 659.25, 880, 1108.73], 0.07, 0.22, 0.8),
    bowl: [
      { type: 'sine', freq: 216, gain: 0.3, duration: 1.6 },
      { type: 'triangle', freq: 432, gain: 0.12, duration: 1.6 }
    ],
    knock: [0, 0.12].map((start) => ({ type: 'sine', freq: 320, freqEnd: 80, gain: 0.3, start, duration: 0.08 }))
  };

  function playClickSound() {
    if (!state.soundEnabled) return;
    try {
      const ctx = getAudioContext();
      if (ctx) playTone(ctx, CLICK_SOUND_DEFS[state.soundPreset] || CLICK_SOUND_DEFS.wood);
    } catch (e) {
      console.warn('Audio play error', e);
    }
  }

  function playCompletionChime() {
    if (!state.soundEnabled || state.completionSoundPreset === 'silent') return;
    try {
      const ctx = getAudioContext();
      if (!ctx) return;
      (COMPLETION_SOUND_DEFS[state.completionSoundPreset] || COMPLETION_SOUND_DEFS.bell)
        .forEach((note) => playTone(ctx, note));
    } catch (e) {
      console.warn('Completion chime audio error', e);
    }
  }

  // ==========================================
  // HAPTICS & WAKE LOCK
  // ==========================================
  const VIBRATION_PATTERNS = { light: 20, medium: 40, strong: 70, double: [25, 40, 25] };

  function triggerHaptic(pattern) {
    if (!state.vibrationEnabled || typeof navigator.vibrate !== 'function') return;
    try {
      navigator.vibrate(pattern || VIBRATION_PATTERNS[state.vibrationIntensity] || 40);
    } catch (e) { /* some browsers throw without user activation */ }
  }

  let wakeLock = null;

  async function updateWakeLock() {
    if (!('wakeLock' in navigator)) return;
    const wanted = state.keepAwake && document.visibilityState === 'visible';
    try {
      if (wanted && !wakeLock) {
        wakeLock = await navigator.wakeLock.request('screen');
        wakeLock.addEventListener('release', () => { wakeLock = null; });
      } else if (!wanted && wakeLock) {
        await wakeLock.release();
        wakeLock = null;
      }
    } catch (e) {
      wakeLock = null;
    }
  }

  // ==========================================
  // DOM REFERENCES
  // ==========================================
  const dom = {
    themeColorMeta: document.querySelector('meta[name="theme-color"]'),
    activeGroupBar: $('active-group-bar'),
    activeGroupTitle: $('active-group-title'),
    activeGroupSub: $('active-group-sub'),
    activeGroupIcon: $('active-group-icon'),
    freeModePills: $('free-mode-target-pills'),
    dhikrCategoryTag: $('dhikr-category-tag'),
    dhikrText: $('dhikr-text-display'),
    dhikrVirtue: $('dhikr-virtue-hint'),
    prevDhikrBtn: $('btn-prev-dhikr'),
    nextDhikrBtn: $('btn-next-dhikr-inline'),
    counterNumber: $('counter-number'),
    counterTargetLabel: $('counter-target-label'),
    ringProgress: $('ring-progress'),
    ringWrapper: $('counter-ring-wrapper'),
    counterContainer: document.querySelector('.counter-container'),
    undoBtn: $('btn-undo'),
    toggleVibBtn: $('btn-toggle-vib'),
    toggleSndBtn: $('btn-toggle-snd'),
    toggleAutoBtn: $('btn-toggle-auto'),
    resetBtn: $('btn-reset-counter'),
    statToday: $('stat-today'),
    statTotal: $('stat-total'),
    statStreak: $('stat-streak'),
    statBestStreak: $('stat-best-streak'),
    weekChart: $('week-chart'),
    presetGroupsList: $('preset-groups-list'),
    customGroupsList: $('custom-groups-list'),
    librarySearch: $('library-search-input'),
    libraryList: $('library-list'),
    navItems: document.querySelectorAll('.nav-item'),
    tabContents: document.querySelectorAll('.tab-content'),
    settingsModal: $('modal-settings'),
    celebrationModal: $('modal-celebration'),
    celebrationTitle: $('celebration-title'),
    celebrationSub: $('celebration-sub'),
    celebrationPrimary: $('btn-celebration-primary'),
    groupEditorModal: $('modal-group-editor'),
    groupEditorForm: $('form-group-editor'),
    groupEditorTitle: $('group-editor-modal-title'),
    groupNameInput: $('custom-group-name'),
    groupIconInput: $('custom-group-icon'),
    batchTargetInput: $('batch-target-val'),
    editorSelectedList: $('group-selected-list'),
    editorSelectedCount: $('editor-selected-count'),
    editorAvailableList: $('group-available-list'),
    editorFilter: $('editor-library-filter'),
    addDhikrModal: $('modal-add-library-dhikr'),
    addDhikrForm: $('form-add-dhikr'),
    categorySuggestions: $('category-suggestions'),
    pwaBanner: $('pwa-install-banner'),
    toast: $('toast')
  };

  // ==========================================
  // TOAST
  // ==========================================
  let toastTimer = null;

  function showToast(message, duration = 2600) {
    dom.toast.textContent = message;
    dom.toast.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => dom.toast.classList.remove('show'), duration);
  }

  // ==========================================
  // MODALS
  // ==========================================
  const modalReturnFocus = new Map();

  function openModal(modal, focusTarget) {
    modalReturnFocus.set(modal, document.activeElement);
    modal.dataset.openedAt = String(Date.now());
    modal.classList.add('active');
    const target = focusTarget || modal.querySelector('.modal-close') || modal.querySelector('button');
    if (target) setTimeout(() => target.focus({ preventScroll: true }), 50);
  }

  function closeModal(modal) {
    if (!modal || !modal.classList.contains('active')) return;
    modal.classList.remove('active');
    const back = modalReturnFocus.get(modal);
    if (back && typeof back.focus === 'function' && document.contains(back)) back.focus({ preventScroll: true });
    modalReturnFocus.delete(modal);
  }

  const getOpenModal = () => document.querySelector('.modal-overlay.active');

  /** Guards against a fast tapper's next tap landing on a just-opened dialog's button. */
  function modalJustOpened(modal) {
    return Date.now() - Number(modal.dataset.openedAt || 0) < MODAL_CLICK_GUARD_MS;
  }

  document.addEventListener('click', (e) => {
    const closer = e.target.closest('[data-close-modal]');
    if (closer) {
      const modal = closer.closest('.modal-overlay');
      if (modal === dom.celebrationModal && modalJustOpened(modal)) return;
      closeModal(modal);
      return;
    }
    // Only the settings sheet closes on a backdrop tap: the editors hold unsaved
    // input, and the celebration dialog would be dismissed by a fast tapper.
    if (e.target === dom.settingsModal) closeModal(dom.settingsModal);
  });

  // ==========================================
  // THEME
  // ==========================================
  function applyTheme(themeName) {
    state.theme = oneOf(themeName, THEMES, 'emerald');
    document.documentElement.setAttribute('data-theme', state.theme);
    if (dom.themeColorMeta) dom.themeColorMeta.setAttribute('content', THEME_COLORS[state.theme]);
    document.querySelectorAll('.theme-pill-btn').forEach((btn) => {
      const active = btn.dataset.theme === state.theme;
      btn.classList.toggle('active', active);
      btn.setAttribute('aria-pressed', String(active));
    });
  }

  // ==========================================
  // RENDER: COUNTER
  // ==========================================
  function renderCounterScreen() {
    const group = getActiveGroup();
    const item = getActiveDhikrItem(group);
    const target = getCurrentTarget(group);
    const total = group.items.length;
    const idx = state.activeDhikrIndex;
    const isFree = Boolean(group.isFreeMode);

    setText(dom.activeGroupTitle, group.title);
    setText(dom.activeGroupIcon, group.icon || '📿');
    setText(dom.activeGroupSub, isFree
      ? 'تسبيح حر ومفتوح'
      : total > 1 ? `الذكر ${fmt(idx + 1)} من ${fmt(total)}` : 'ذكر واحد');

    dom.freeModePills.hidden = !isFree;
    if (isFree) {
      dom.freeModePills.querySelectorAll('.target-pill-btn').forEach((btn) => {
        const active = parseInt(btn.dataset.target, 10) === state.freeModeTarget;
        btn.classList.toggle('active', active);
        btn.setAttribute('aria-pressed', String(active));
      });
    }

    const showNav = !isFree && total > 1;
    dom.prevDhikrBtn.hidden = !showNav;
    dom.nextDhikrBtn.hidden = !showNav;
    dom.prevDhikrBtn.disabled = !showNav || idx === 0;
    dom.nextDhikrBtn.disabled = !showNav || idx >= total - 1;

    setText(dom.dhikrCategoryTag, item.title || item.category || 'أذكار');
    setText(dom.dhikrText, item.text);
    const len = item.text.length;
    dom.dhikrText.classList.toggle('is-medium', len > 45 && len <= 120);
    dom.dhikrText.classList.toggle('is-long', len > 120);
    dom.counterContainer.classList.toggle('has-long-text', len > 120);
    if (dom.dhikrText.dataset.itemKey !== `${group.id}:${idx}`) {
      dom.dhikrText.dataset.itemKey = `${group.id}:${idx}`;
      dom.dhikrText.scrollTop = 0;
      dom.dhikrVirtue.classList.remove('expanded');
    }
    setText(dom.dhikrVirtue, item.virtue || '');

    const countText = fmt(state.currentCount);
    setText(dom.counterNumber, countText);
    dom.counterNumber.dataset.digits = String(Math.max(3, String(state.currentCount).length));
    setText(dom.counterTargetLabel, target > 0 ? `الهدف: ${fmt(target)}` : 'هدف مفتوح ∞');

    const percent = target > 0 ? Math.min(state.currentCount / target, 1) : (state.currentCount > 0 ? 1 : 0);
    dom.ringProgress.style.strokeDashoffset = String(RING_CIRCUMFERENCE * (1 - percent));
    dom.ringProgress.classList.toggle('is-empty', percent === 0);
    dom.ringWrapper.setAttribute('aria-label', `اضغط للتسبيح. العدد ${countText}`);

    setToolState(dom.toggleVibBtn, state.vibrationEnabled);
    setToolState(dom.toggleSndBtn, state.soundEnabled);
    setToolState(dom.toggleAutoBtn, state.autoAdvance);
    dom.toggleAutoBtn.disabled = isFree;
    dom.undoBtn.disabled = state.currentCount === 0;
  }

  function setToolState(btn, on) {
    btn.classList.toggle('active', on);
    btn.setAttribute('aria-pressed', String(on));
  }

  function renderFreeModePillLabels() {
    dom.freeModePills.querySelectorAll('.target-pill-btn').forEach((btn) => {
      const value = parseInt(btn.dataset.target, 10);
      btn.textContent = value === 0 ? 'مفتوح ∞' : fmt(value);
    });
  }

  function spawnRipple(e) {
    const rect = dom.ringWrapper.getBoundingClientRect();
    const size = rect.width;
    const x = e && Number.isFinite(e.clientX) ? e.clientX - rect.left : rect.width / 2;
    const y = e && Number.isFinite(e.clientY) ? e.clientY - rect.top : rect.height / 2;
    const ripple = h('span', { class: 'ripple-effect' });
    ripple.style.width = ripple.style.height = `${size}px`;
    ripple.style.left = `${x - size / 2}px`;
    ripple.style.top = `${y - size / 2}px`;
    dom.ringWrapper.appendChild(ripple);
    ripple.addEventListener('animationend', () => ripple.remove(), { once: true });
    setTimeout(() => ripple.remove(), 800);
  }

  function flashRingComplete() {
    dom.ringWrapper.classList.remove('is-complete');
    void dom.ringWrapper.offsetWidth; // restart animation
    dom.ringWrapper.classList.add('is-complete');
  }

  // ==========================================
  // COUNTER ACTIONS
  // ==========================================
  function cancelPendingAdvance() {
    if (state.advanceTimer) {
      clearTimeout(state.advanceTimer);
      state.advanceTimer = null;
    }
  }

  function incrementCounter(e) {
    // Ignore taps while a dialog is up or while auto-advancing, so fast tapping
    // can't overshoot into (or skip) the next dhikr.
    if (getOpenModal() || state.advanceTimer) return;

    state.currentCount += 1;
    recordCount(1);
    saveActiveState();

    triggerHaptic();
    playClickSound();
    spawnRipple(e);
    renderCounterScreen();

    const target = getCurrentTarget();
    if (target > 0 && state.currentCount === target) handleTargetReached();
  }

  function undoLastCount() {
    if (state.currentCount <= 0 || state.advanceTimer) return;
    state.currentCount -= 1;
    recordCount(-1);
    saveActiveState();
    triggerHaptic(15);
    renderCounterScreen();
  }

  function goToDhikr(index) {
    cancelPendingAdvance();
    const group = getActiveGroup();
    state.activeDhikrIndex = Math.max(0, Math.min(index, group.items.length - 1));
    state.currentCount = 0;
    saveActiveState();
    renderCounterScreen();
  }

  function selectGroup(groupId) {
    cancelPendingAdvance();
    if (groupId !== state.activeGroupId) {
      state.activeGroupId = groupId;
      state.activeDhikrIndex = 0;
      state.currentCount = 0;
      saveActiveState();
    }
    switchTab('tab-counter');
  }

  function handleTargetReached() {
    const group = getActiveGroup();
    triggerHaptic([100, 80, 200]);
    playCompletionChime();
    flashRingComplete();

    if (group.isFreeMode) {
      showCelebration('free', group);
      return;
    }

    const isLast = state.activeDhikrIndex >= group.items.length - 1;
    if (state.autoAdvance && !isLast) {
      state.advanceTimer = setTimeout(() => {
        state.advanceTimer = null;
        goToDhikr(state.activeDhikrIndex + 1);
      }, AUTO_ADVANCE_DELAY_MS);
    } else {
      showCelebration(isLast ? 'group-done' : 'item-done', group);
    }
  }

  let celebrationAction = null;

  function showCelebration(kind, group) {
    const item = getActiveDhikrItem(group);
    let title;
    let sub;
    let primaryLabel;

    if (kind === 'free') {
      title = `أتممت ${fmt(state.freeModeTarget)} تسبيحة`;
      sub = 'تقبل الله منك، يمكنك متابعة العد أو بدء دورة جديدة';
      primaryLabel = 'دورة جديدة ↺';
      celebrationAction = () => goToDhikr(0);
    } else if (kind === 'group-done') {
      title = group.items.length > 1 ? `مبارك! أتممت ${group.title}` : `أتممت: ${truncate(item.title || item.text, 40)}`;
      sub = 'تقبل الله طاعتك وجعلها في ميزان حسناتك';
      primaryLabel = 'إعادة من البداية ↺';
      celebrationAction = () => goToDhikr(0);
    } else {
      title = `أتممت: ${truncate(item.title || item.text, 40)}`;
      sub = 'واصل بالذكر التالي';
      primaryLabel = 'الذكر التالي ←';
      celebrationAction = () => goToDhikr(state.activeDhikrIndex + 1);
    }

    dom.celebrationTitle.textContent = title;
    dom.celebrationSub.textContent = sub;
    dom.celebrationPrimary.textContent = primaryLabel;
    openModal(dom.celebrationModal, dom.celebrationPrimary);
  }

  dom.celebrationPrimary.addEventListener('click', () => {
    if (modalJustOpened(dom.celebrationModal)) return;
    closeModal(dom.celebrationModal);
    if (celebrationAction) celebrationAction();
    celebrationAction = null;
  });

  // Ring input: pointerdown for zero-latency counting on touch screens.
  dom.ringWrapper.addEventListener('pointerdown', (e) => {
    if (e.pointerType === 'mouse' && e.button !== 0) return;
    e.preventDefault();
    getAudioContext();
    dom.ringWrapper.classList.add('is-pressed');
    incrementCounter(e);
  });
  ['pointerup', 'pointercancel', 'pointerleave'].forEach((type) => {
    dom.ringWrapper.addEventListener(type, () => dom.ringWrapper.classList.remove('is-pressed'));
  });
  dom.ringWrapper.addEventListener('contextmenu', (e) => e.preventDefault());

  // Keyboard: Space/Enter/↑ counts, Backspace/↓ undoes (counter tab, nothing else focused).
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      const modal = getOpenModal();
      if (modal) closeModal(modal);
      return;
    }
    if (getOpenModal() || state.activeTab !== 'tab-counter' || e.ctrlKey || e.metaKey || e.altKey) return;
    const t = e.target;
    if (t !== dom.ringWrapper && t.closest && t.closest('input, textarea, select, button, a')) return;

    if (e.key === ' ' || e.key === 'Enter' || e.key === 'ArrowUp' || e.key === '+') {
      e.preventDefault();
      if (!e.repeat) incrementCounter(null);
    } else if (e.key === 'Backspace' || e.key === 'ArrowDown' || e.key === '-') {
      e.preventDefault();
      undoLastCount();
    }
  });

  dom.activeGroupBar.addEventListener('click', () => switchTab('tab-groups'));
  dom.prevDhikrBtn.addEventListener('click', () => goToDhikr(state.activeDhikrIndex - 1));
  dom.nextDhikrBtn.addEventListener('click', () => goToDhikr(state.activeDhikrIndex + 1));
  dom.dhikrVirtue.addEventListener('click', () => dom.dhikrVirtue.classList.toggle('expanded'));

  dom.freeModePills.addEventListener('click', (e) => {
    const btn = e.target.closest('.target-pill-btn');
    if (!btn) return;
    const value = parseInt(btn.dataset.target, 10);
    if (value === state.freeModeTarget) return;
    state.freeModeTarget = value;
    saveSettings();
    // Keep the running count unless it's already past the new target.
    if (value > 0 && state.currentCount >= value) state.currentCount = 0;
    saveActiveState();
    renderCounterScreen();
  });

  dom.undoBtn.addEventListener('click', undoLastCount);

  dom.toggleVibBtn.addEventListener('click', () => {
    state.vibrationEnabled = !state.vibrationEnabled;
    saveSettings();
    triggerHaptic();
    renderCounterScreen();
    showToast(state.vibrationEnabled ? 'تم تفعيل الاهتزاز' : 'تم إيقاف الاهتزاز', 1400);
  });

  dom.toggleSndBtn.addEventListener('click', () => {
    state.soundEnabled = !state.soundEnabled;
    saveSettings();
    playClickSound();
    renderCounterScreen();
    showToast(state.soundEnabled ? 'تم تفعيل الصوت' : 'تم كتم الصوت', 1400);
  });

  dom.toggleAutoBtn.addEventListener('click', () => {
    state.autoAdvance = !state.autoAdvance;
    saveSettings();
    renderCounterScreen();
    showToast(state.autoAdvance ? 'الانتقال التلقائي للذكر التالي: مفعّل' : 'الانتقال التلقائي: متوقف', 1600);
  });

  dom.resetBtn.addEventListener('click', () => {
    if (state.currentCount === 0) return;
    if (confirm('هل تريد إعادة ضبط العداد للذكر الحالي؟')) {
      cancelPendingAdvance();
      state.currentCount = 0;
      saveActiveState();
      renderCounterScreen();
    }
  });

  function activateFreeMode() {
    selectGroup(FREE_MODE_ID);
  }
  $('btn-free-mode-quick').addEventListener('click', activateFreeMode);
  $('btn-launch-free-mode').addEventListener('click', activateFreeMode);

  // ==========================================
  // RENDER: STATS
  // ==========================================
  const WEEKDAY_SHORT = ['أحد', 'إثنين', 'ثلاثاء', 'أربعاء', 'خميس', 'جمعة', 'سبت'];

  function renderStatsScreen() {
    setText(dom.statToday, fmtGrouped(getTodayCount()));
    setText(dom.statTotal, fmtGrouped(state.totalCount));
    setText(dom.statStreak, fmtGrouped(getDisplayStreak()));
    setText(dom.statBestStreak, fmtGrouped(state.bestStreak));

    const today = dateKey();
    const days = [];
    for (let i = 6; i >= 0; i--) {
      const key = shiftDateKey(today, -i);
      days.push({ key, count: state.history[key] || 0 });
    }
    const max = Math.max(1, ...days.map((d) => d.count));

    dom.weekChart.replaceChildren(...days.map((d) => {
      const weekday = new Date(keyToUTC(d.key)).getUTCDay();
      const fill = h('div', { class: 'week-bar-fill' });
      fill.style.height = `${Math.round((d.count / max) * 100)}%`;
      return h('div', {
        class: `week-bar${d.count > 0 ? ' has-value' : ''}${d.key === today ? ' is-today' : ''}`,
        title: `${d.key}: ${fmtGrouped(d.count)}`
      },
      h('span', { class: 'week-bar-value' }, d.count > 0 ? fmtGrouped(d.count) : ''),
      fill,
      h('span', { class: 'week-bar-label' }, d.key === today ? 'اليوم' : WEEKDAY_SHORT[weekday]));
    }));
    dom.weekChart.setAttribute('aria-label',
      `تسبيحات آخر سبعة أيام: ${days.map((d) => fmtGrouped(d.count)).join('، ')}`);
  }

  // ==========================================
  // RENDER: GROUPS
  // ==========================================
  function groupCard(group, { description, actions }) {
    const isActive = group.id === state.activeGroupId;
    return h('div', { class: `group-card-item${isActive ? ' selected-active' : ''}` },
      h('button', {
        type: 'button',
        class: 'group-card-main',
        'aria-current': isActive ? 'true' : null,
        onclick: () => selectGroup(group.id)
      },
      h('span', { class: 'group-avatar', 'aria-hidden': 'true' }, group.icon || '📿'),
      h('span', { class: 'group-card-text' },
        h('span', { class: 'group-details-title' }, group.title),
        h('span', { class: 'group-details-desc' }, description))),
      h('div', { class: 'group-card-actions' }, actions));
  }

  function renderGroupsScreen() {
    dom.presetGroupsList.replaceChildren(...PRESET_GROUPS.map((g) => groupCard(g, {
      description: `${g.description} · ${athkarCountLabel(g.items.length)}`,
      actions: [
        h('button', {
          type: 'button',
          class: 'sm-btn',
          title: 'نسخ المجموعة وتعديلها',
          onclick: () => duplicateGroup(g)
        }, '📋 نسخ')
      ]
    })));

    if (state.customGroups.length === 0) {
      dom.customGroupsList.replaceChildren(h('div', { class: 'empty-state' },
        'لا توجد مجموعات مخصصة بعد. أنشئ مجموعتك الخاصة أو انسخ إحدى المجموعات الجاهزة وعدّلها.'));
      return;
    }

    dom.customGroupsList.replaceChildren(...state.customGroups.map((g) => groupCard(g, {
      description: athkarCountLabel(g.items.length),
      actions: [
        h('button', {
          type: 'button', class: 'sm-btn sm-btn-icon', title: 'تعديل', 'aria-label': `تعديل ${g.title}`,
          onclick: () => openGroupEditor(g)
        }, '✏️'),
        h('button', {
          type: 'button', class: 'sm-btn sm-btn-icon', title: 'نسخ', 'aria-label': `نسخ ${g.title}`,
          onclick: () => duplicateGroup(g)
        }, '📋'),
        h('button', {
          type: 'button', class: 'sm-btn sm-btn-icon', title: 'حذف', 'aria-label': `حذف ${g.title}`,
          onclick: () => deleteCustomGroup(g)
        }, '🗑️')
      ]
    })));
  }

  function deleteCustomGroup(group) {
    if (!confirm(`هل أنت متأكد من حذف مجموعة "${group.title}"؟`)) return;
    state.customGroups = state.customGroups.filter((g) => g.id !== group.id);
    saveCustomGroups();
    if (state.activeGroupId === group.id) {
      cancelPendingAdvance();
      state.activeGroupId = DEFAULT_GROUP_ID;
      state.activeDhikrIndex = 0;
      state.currentCount = 0;
      saveActiveState();
    }
    renderGroupsScreen();
    showToast('تم حذف المجموعة');
  }

  function duplicateGroup(group) {
    openGroupEditor({
      title: `${group.title} (نسخة)`,
      icon: group.icon,
      items: group.items
    }, { asNew: true });
  }

  // ==========================================
  // RENDER: LIBRARY
  // ==========================================
  const searchIndex = new WeakMap();

  function searchableText(item) {
    if (!searchIndex.has(item)) {
      searchIndex.set(item, normalizeArabic([item.title, item.text, item.category, item.virtue, item.transliteration].join(' ')));
    }
    return searchIndex.get(item);
  }

  function renderLibraryScreen() {
    const query = normalizeArabic(dom.librarySearch.value);
    const terms = query ? query.split(' ') : [];
    const items = getFullLibrary().filter((item) => {
      if (!terms.length) return true;
      const hay = searchableText(item);
      return terms.every((t) => hay.includes(t));
    });

    if (items.length === 0) {
      dom.libraryList.replaceChildren(h('div', { class: 'empty-state' }, 'لا توجد نتائج مطابقة للبحث.'));
      return;
    }

    dom.libraryList.replaceChildren(...items.map((item) => h('div', { class: 'library-item-card' },
      h('div', { class: 'library-item-header' },
        h('span', { class: 'dhikr-category-tag' }, item.category),
        h('span', { class: 'library-item-target' }, `الهدف: ${fmt(item.defaultTarget || 33)}`)),
      item.title ? h('div', { class: 'library-item-title' }, item.title) : null,
      h('div', { class: 'library-item-text' }, item.text),
      item.virtue ? h('div', { class: 'library-item-virtue' }, item.virtue) : null,
      h('div', { class: 'library-item-actions' },
        item.isCustom ? h('button', {
          type: 'button',
          class: 'sm-btn sm-btn-danger',
          onclick: () => deleteLibraryItem(item)
        }, 'حذف') : null,
        h('button', {
          type: 'button',
          class: 'sm-btn sm-btn-gold',
          onclick: () => selectGroup(LIB_PREFIX + item.id)
        }, 'سبّح بهذا الذكر الآن')))));
  }

  function deleteLibraryItem(item) {
    if (!confirm('حذف هذا الذكر من المكتبة؟ (سيبقى في أي مجموعة أضفته إليها)')) return;
    state.userCustomAthkar = state.userCustomAthkar.filter((i) => i.id !== item.id);
    saveUserCustomAthkar();
    if (state.activeGroupId === LIB_PREFIX + item.id) {
      state.activeGroupId = DEFAULT_GROUP_ID;
      state.activeDhikrIndex = 0;
      state.currentCount = 0;
      saveActiveState();
    }
    renderLibraryScreen();
    showToast('تم حذف الذكر');
  }

  dom.librarySearch.addEventListener('input', renderLibraryScreen);

  // Add dhikr to library
  $('btn-open-add-dhikr-modal').addEventListener('click', () => {
    const categories = [...new Set(getFullLibrary().map((i) => i.category))];
    dom.categorySuggestions.replaceChildren(...categories.map((c) => h('option', { value: c })));
    openModal(dom.addDhikrModal, $('add-dhikr-text'));
  });

  dom.addDhikrForm.addEventListener('submit', (e) => {
    e.preventDefault();
    const textInput = $('add-dhikr-text');
    const text = textInput.value.trim();
    if (!text) {
      textInput.classList.add('is-invalid');
      textInput.focus();
      showToast('يرجى كتابة نص الذكر');
      return;
    }
    textInput.classList.remove('is-invalid');

    state.userCustomAthkar.unshift({
      id: uid('custom_lib'),
      text,
      category: $('add-dhikr-category').value.trim() || 'أذكار',
      virtue: $('add-dhikr-virtue').value.trim(),
      defaultTarget: sanitizeTarget($('add-dhikr-target').value),
      isCustom: true
    });
    saveUserCustomAthkar();

    textInput.value = '';
    $('add-dhikr-virtue').value = '';
    closeModal(dom.addDhikrModal);
    dom.librarySearch.value = '';
    renderLibraryScreen();
    showToast('تمت إضافة الذكر إلى المكتبة');
  });

  // ==========================================
  // GROUP EDITOR
  // ==========================================
  function openGroupEditor(group = null, { asNew = false } = {}) {
    const editor = state.editor;
    editor.groupId = group && !asNew ? group.id : null;
    editor.items = group
      ? group.items.map((i) => {
        const r = resolveItem(i);
        return { id: r.id, text: r.text, target: r.target };
      })
      : [];
    editor.filter = '';

    dom.groupEditorTitle.textContent = editor.groupId ? `تعديل: ${group.title}` : 'إنشاء مجموعة أذكار مخصصة';
    dom.groupNameInput.value = group ? group.title : '';
    dom.groupNameInput.classList.remove('is-invalid');
    dom.groupIconInput.value = (group && group.icon) || '📿';
    dom.editorFilter.value = '';

    renderGroupEditor();
    openModal(dom.groupEditorModal, dom.groupNameInput);
  }

  function renderGroupEditor() {
    const { items } = state.editor;
    setText(dom.editorSelectedCount, fmt(items.length));

    if (items.length === 0) {
      dom.editorSelectedList.replaceChildren(h('div', { class: 'empty-state' }, 'لم تختر أي ذكر بعد. أضف من القائمة بالأسفل.'));
    } else {
      dom.editorSelectedList.replaceChildren(...items.map((item, index) => {
        const display = resolveItem(item);
        const targetInput = h('input', {
          type: 'number',
          class: 'target-input',
          min: '1',
          max: String(MAX_TARGET),
          inputmode: 'numeric',
          value: String(item.target),
          'aria-label': 'الهدف'
        });
        targetInput.addEventListener('input', () => {
          item.target = sanitizeTarget(targetInput.value, item.target);
        });
        targetInput.addEventListener('blur', () => { targetInput.value = String(item.target); });

        return h('div', { class: 'editor-row' },
          h('span', { class: 'editor-row-index' }, fmt(index + 1)),
          h('span', { class: 'editor-row-text' }, display.title || display.text),
          h('div', { class: 'editor-row-controls' },
            h('button', {
              type: 'button', class: 'reorder-btn', title: 'تحريك لأعلى', 'aria-label': 'تحريك لأعلى',
              disabled: index === 0, onclick: () => moveEditorItem(index, -1)
            }, '▲'),
            h('button', {
              type: 'button', class: 'reorder-btn', title: 'تحريك لأسفل', 'aria-label': 'تحريك لأسفل',
              disabled: index === items.length - 1, onclick: () => moveEditorItem(index, 1)
            }, '▼'),
            targetInput,
            h('button', {
              type: 'button', class: 'reorder-btn reorder-btn--remove', title: 'إزالة', 'aria-label': 'إزالة',
              onclick: () => { items.splice(index, 1); renderGroupEditor(); }
            }, '✕')));
      }));
    }

    renderEditorAvailable();
  }

  function renderEditorAvailable() {
    const selectedIds = new Set(state.editor.items.map((i) => i.id));
    const query = normalizeArabic(state.editor.filter);
    const available = getFullLibrary().filter((item) =>
      !selectedIds.has(item.id) && (!query || searchableText(item).includes(query)));

    if (available.length === 0) {
      dom.editorAvailableList.replaceChildren(h('div', { class: 'empty-state' },
        query ? 'لا توجد نتائج.' : 'أضفت جميع أذكار المكتبة.'));
      return;
    }

    dom.editorAvailableList.replaceChildren(...available.map((item) => h('div', { class: 'editor-row' },
      h('span', { class: 'editor-row-text' }, item.title || item.text),
      h('button', {
        type: 'button',
        class: 'add-btn',
        'aria-label': `إضافة ${item.title || truncate(item.text, 30)}`,
        onclick: () => {
          state.editor.items.push({ id: item.id, text: item.text, target: item.defaultTarget || 33 });
          renderGroupEditor();
          dom.editorSelectedList.scrollTop = dom.editorSelectedList.scrollHeight;
        }
      }, '+ إضافة'))));
  }

  function moveEditorItem(index, delta) {
    const items = state.editor.items;
    const to = index + delta;
    if (to < 0 || to >= items.length) return;
    [items[index], items[to]] = [items[to], items[index]];
    renderGroupEditor();
  }

  dom.editorFilter.addEventListener('input', () => {
    state.editor.filter = dom.editorFilter.value;
    renderEditorAvailable();
  });

  $('btn-apply-batch-target').addEventListener('click', () => {
    if (state.editor.items.length === 0) {
      showToast('اختر أذكاراً أولاً');
      return;
    }
    const value = sanitizeTarget(dom.batchTargetInput.value, 100);
    dom.batchTargetInput.value = String(value);
    state.editor.items.forEach((item) => { item.target = value; });
    renderGroupEditor();
    showToast(`تم تطبيق الهدف ${fmt(value)} على جميع الأذكار`);
  });

  $('btn-create-group').addEventListener('click', () => openGroupEditor(null));

  dom.groupEditorForm.addEventListener('submit', (e) => {
    e.preventDefault();
    const title = dom.groupNameInput.value.trim();
    if (!title) {
      dom.groupNameInput.classList.add('is-invalid');
      dom.groupNameInput.focus();
      showToast('يرجى إدخال اسم المجموعة');
      return;
    }
    dom.groupNameInput.classList.remove('is-invalid');
    if (state.editor.items.length === 0) {
      showToast('يرجى اختيار ذكر واحد على الأقل');
      return;
    }

    const icon = firstGrapheme(dom.groupIconInput.value) || '📿';
    const items = state.editor.items.map((i) => ({ id: i.id, text: i.text, target: sanitizeTarget(i.target) }));
    const existing = state.editor.groupId && state.customGroups.find((g) => g.id === state.editor.groupId);

    if (existing) {
      Object.assign(existing, { title, icon, items });
      if (existing.id === state.activeGroupId) {
        cancelPendingAdvance();
        state.activeDhikrIndex = Math.min(state.activeDhikrIndex, items.length - 1);
        state.currentCount = 0;
        saveActiveState();
      }
    } else {
      state.customGroups.push({ id: uid('custom'), title, icon, isPreset: false, items });
    }

    saveCustomGroups();
    closeModal(dom.groupEditorModal);
    renderGroupsScreen();
    showToast(existing ? 'تم حفظ التعديلات' : 'تم إنشاء المجموعة');
  });

  // ==========================================
  // TABS
  // ==========================================
  function switchTab(tabId) {
    state.activeTab = tabId;
    dom.navItems.forEach((item) => {
      const active = item.dataset.tab === tabId;
      item.classList.toggle('active', active);
      if (active) item.setAttribute('aria-current', 'page');
      else item.removeAttribute('aria-current');
    });
    dom.tabContents.forEach((tab) => tab.classList.toggle('active', tab.id === tabId));
    renderTab(tabId);
  }

  function renderTab(tabId) {
    if (tabId === 'tab-counter') renderCounterScreen();
    else if (tabId === 'tab-groups') renderGroupsScreen();
    else if (tabId === 'tab-library') renderLibraryScreen();
    else if (tabId === 'tab-stats') renderStatsScreen();
  }

  dom.navItems.forEach((item) => item.addEventListener('click', () => switchTab(item.dataset.tab)));

  // ==========================================
  // SETTINGS
  // ==========================================
  const settingsControls = {
    vib: $('setting-vib-check'),
    vibIntensity: $('setting-vib-intensity'),
    snd: $('setting-snd-check'),
    soundPreset: $('setting-sound-preset'),
    completionPreset: $('setting-completion-preset'),
    auto: $('setting-auto-check'),
    wakeLock: $('setting-wakelock-check'),
    numerals: $('setting-numerals')
  };

  function syncSettingsControls() {
    const c = settingsControls;
    c.vib.checked = state.vibrationEnabled;
    c.vibIntensity.value = state.vibrationIntensity;
    c.vibIntensity.disabled = !state.vibrationEnabled;
    c.snd.checked = state.soundEnabled;
    c.soundPreset.value = state.soundPreset;
    c.soundPreset.disabled = !state.soundEnabled;
    c.completionPreset.value = state.completionSoundPreset;
    c.completionPreset.disabled = !state.soundEnabled;
    c.auto.checked = state.autoAdvance;
    c.wakeLock.checked = state.keepAwake;
    c.numerals.value = state.numerals;
    applyTheme(state.theme);
  }

  $('btn-open-settings').addEventListener('click', () => {
    syncSettingsControls();
    openModal(dom.settingsModal);
  });

  document.querySelectorAll('.theme-pill-btn').forEach((btn) => {
    btn.addEventListener('click', () => {
      applyTheme(btn.dataset.theme);
      saveSettings();
    });
  });

  function bindSetting(control, event, apply) {
    control.addEventListener(event, () => {
      apply(control);
      saveSettings();
      syncSettingsControls();
      renderCounterScreen();
    });
  }

  bindSetting(settingsControls.vib, 'change', (c) => {
    state.vibrationEnabled = c.checked;
    triggerHaptic();
  });
  bindSetting(settingsControls.vibIntensity, 'change', (c) => {
    state.vibrationIntensity = oneOf(c.value, VIB_INTENSITIES, 'medium');
    triggerHaptic();
  });
  bindSetting(settingsControls.snd, 'change', (c) => {
    state.soundEnabled = c.checked;
    playClickSound();
  });
  bindSetting(settingsControls.soundPreset, 'change', (c) => {
    state.soundPreset = oneOf(c.value, CLICK_SOUNDS, 'wood');
    playClickSound();
  });
  bindSetting(settingsControls.completionPreset, 'change', (c) => {
    state.completionSoundPreset = oneOf(c.value, COMPLETION_SOUNDS, 'bell');
    playCompletionChime();
  });
  bindSetting(settingsControls.auto, 'change', (c) => {
    state.autoAdvance = c.checked;
  });
  bindSetting(settingsControls.wakeLock, 'change', (c) => {
    if (c.checked && !('wakeLock' in navigator)) {
      c.checked = false;
      showToast('خاصية إبقاء الشاشة مضاءة غير مدعومة في هذا المتصفح');
    }
    state.keepAwake = c.checked;
    updateWakeLock();
  });
  bindSetting(settingsControls.numerals, 'change', (c) => {
    state.numerals = oneOf(c.value, NUMERALS, 'latn');
    updateFormatters();
    renderFreeModePillLabels();
    renderTab(state.activeTab);
  });

  // ==========================================
  // BACKUP: EXPORT / IMPORT / RESET
  // ==========================================
  const BACKUP_KEYS = Object.values(KEYS);

  $('btn-export-data').addEventListener('click', () => {
    const data = {};
    BACKUP_KEYS.forEach((key) => {
      const value = storage.get(key);
      if (value !== null) data[key] = value;
    });
    const payload = { app: 'subha', schema: SCHEMA_VERSION, exportedAt: new Date().toISOString(), data };
    const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const link = h('a', { href: url, download: `subha-backup-${dateKey()}.json` });
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
    showToast('تم تصدير نسخة احتياطية');
  });

  const importInput = $('import-file-input');
  $('btn-import-data').addEventListener('click', () => importInput.click());

  importInput.addEventListener('change', async () => {
    const file = importInput.files && importInput.files[0];
    importInput.value = '';
    if (!file) return;
    try {
      const payload = JSON.parse(await file.text());
      if (!payload || payload.app !== 'subha' || typeof payload.data !== 'object') throw new Error('invalid');
      if (!confirm('سيتم استبدال بياناتك الحالية بالنسخة الاحتياطية. متابعة؟')) return;
      BACKUP_KEYS.forEach((key) => storage.remove(key));
      Object.entries(payload.data).forEach(([key, value]) => {
        if (BACKUP_KEYS.includes(key) && typeof value === 'string') storage.set(key, value);
      });
      if (!payload.data[KEYS.schema]) storage.set(KEYS.schema, 1);
      location.reload();
    } catch (e) {
      showToast('ملف النسخة الاحتياطية غير صالح');
    }
  });

  $('btn-reset-stats').addEventListener('click', () => {
    if (!confirm('سيتم مسح جميع الإحصائيات (اليوم، المجموع، المواظبة). متابعة؟')) return;
    state.history = {};
    state.totalCount = 0;
    state.streak = 0;
    state.bestStreak = 0;
    state.lastCountDate = null;
    saveStats();
    renderStatsScreen();
    showToast('تم مسح الإحصائيات');
  });

  // ==========================================
  // PWA: INSTALL + SERVICE WORKER
  // ==========================================
  const isStandalone = () =>
    (window.matchMedia && window.matchMedia('(display-mode: standalone)').matches) || navigator.standalone === true;
  const isIOS = () =>
    /iphone|ipad|ipod/i.test(navigator.userAgent) ||
    (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);

  if (!isStandalone()) dom.pwaBanner.hidden = false;

  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    state.deferredInstallPrompt = e;
    dom.pwaBanner.hidden = false;
  });

  window.addEventListener('appinstalled', () => {
    dom.pwaBanner.hidden = true;
    state.deferredInstallPrompt = null;
    showToast('تم تثبيت التطبيق بنجاح');
  });

  $('btn-banner-install').addEventListener('click', async () => {
    const prompt = state.deferredInstallPrompt;
    if (prompt) {
      prompt.prompt();
      const { outcome } = await prompt.userChoice;
      if (outcome === 'accepted') dom.pwaBanner.hidden = true;
      state.deferredInstallPrompt = null;
    } else if (isIOS()) {
      showToast('من زر المشاركة ⬆️ في Safari اختر «إضافة إلى الشاشة الرئيسية»', 6000);
    } else {
      showToast('من قائمة المتصفح ⋮ اختر «تثبيت التطبيق» أو «إضافة إلى الشاشة الرئيسية»', 6000);
    }
  });

  if ('serviceWorker' in navigator && location.protocol !== 'file:') {
    window.addEventListener('load', () => {
      // Only announce updates when an older worker was already in control (not on first install).
      const hadController = Boolean(navigator.serviceWorker.controller);
      navigator.serviceWorker.register('sw.js').then((reg) => {
        reg.addEventListener('updatefound', () => {
          const worker = reg.installing;
          if (!worker) return;
          worker.addEventListener('statechange', () => {
            if (worker.state === 'activated' && hadController) {
              showToast('تم تحديث التطبيق، أعد فتحه لتطبيق التحديث', 4000);
            }
          });
        });
      }).catch((err) => console.warn('SW registration failed:', err));
    });
  }

  // ==========================================
  // LIFECYCLE
  // ==========================================
  document.addEventListener('visibilitychange', () => {
    updateWakeLock();
    // Re-render on return so "today" rolls over correctly after midnight.
    if (document.visibilityState === 'visible') renderTab(state.activeTab);
  });

  // Deep links (used by manifest shortcuts): ?action=free or ?group=<id>
  function handleLaunchParams() {
    const params = new URLSearchParams(location.search);
    const groupId = params.get('action') === 'free' ? FREE_MODE_ID : params.get('group');
    if (groupId && getGroup(groupId)) selectGroup(groupId);
    if (params.toString() && history.replaceState) {
      history.replaceState(null, '', location.pathname);
    }
  }

  // ==========================================
  // BOOT
  // ==========================================
  applyTheme(state.theme);
  renderFreeModePillLabels();
  handleLaunchParams();
  renderCounterScreen();
  updateWakeLock();
})();
