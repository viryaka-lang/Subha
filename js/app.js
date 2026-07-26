/**
 * السبحة الرقمية الحديثة - Subhah PWA Logic
 * Advanced Themes, Sound Presets, Vibration Intensity, Custom Library & Completion Sound Selector
 */

document.addEventListener('DOMContentLoaded', () => {
  // ==========================================
  // STATE MANAGEMENT
  // ==========================================
  const state = {
    // Settings
    vibrationEnabled: JSON.parse(localStorage.getItem('subha_vibration') ?? 'true'),
    vibrationIntensity: localStorage.getItem('subha_vib_intensity') || 'medium', // light, medium, strong, double
    soundEnabled: JSON.parse(localStorage.getItem('subha_sound') ?? 'true'),
    soundPreset: localStorage.getItem('subha_sound_preset') || 'wood', // wood, crystal, metal, beep
    completionSoundPreset: localStorage.getItem('subha_completion_preset') || 'bell', // bell, fanfare, harp, bowl, knock, silent
    autoAdvance: JSON.parse(localStorage.getItem('subha_auto_advance') ?? 'true'),
    theme: localStorage.getItem('subha_theme') || 'emerald', // emerald, midnight, sapphire, amber, light

    // User Custom Athkar in Library
    userCustomAthkar: JSON.parse(localStorage.getItem('subha_custom_library') || '[]'),

    // Groups & Custom Groups
    customGroups: JSON.parse(localStorage.getItem('subha_custom_groups') || '[]'),
    activeGroupId: localStorage.getItem('subha_active_group') || 'preset_post_prayer',
    activeDhikrIndex: parseInt(localStorage.getItem('subha_active_dhikr_idx') || '0', 10),

    // Active Counter State
    currentCount: parseInt(localStorage.getItem('subha_current_count') || '0', 10),

    // Stats
    todayCount: parseInt(localStorage.getItem('subha_today_count') || '0', 10),
    totalCount: parseInt(localStorage.getItem('subha_total_count') || '0', 10),
    lastActiveDate: localStorage.getItem('subha_last_date') || new Date().toISOString().slice(0, 10),
    streakDays: parseInt(localStorage.getItem('subha_streak') || '1', 10),

    // PWA Prompt
    deferredInstallPrompt: null
  };

  // Apply Theme on Boot
  applyTheme(state.theme);

  function applyTheme(themeName) {
    state.theme = themeName;
    document.documentElement.setAttribute('data-theme', themeName);
    localStorage.setItem('subha_theme', themeName);

    document.querySelectorAll('.theme-pill-btn').forEach(btn => {
      btn.classList.toggle('active', btn.dataset.theme === themeName);
    });
  }

  function getFullLibrary() {
    return [...ATHKAR_LIBRARY, ...state.userCustomAthkar];
  }

  // Check Daily Reset for stats
  const currentDateStr = new Date().toISOString().slice(0, 10);
  if (state.lastActiveDate !== currentDateStr) {
    const lastDate = new Date(state.lastActiveDate);
    const today = new Date(currentDateStr);
    const diffTime = Math.abs(today - lastDate);
    const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24));

    if (diffDays === 1) {
      state.streakDays += 1;
    } else if (diffDays > 1) {
      state.streakDays = 1;
    }
    state.todayCount = 0;
    state.lastActiveDate = currentDateStr;
    saveStats();
  }

  // Web Audio Context
  let audioCtx = null;
  function getAudioContext() {
    if (!audioCtx) {
      const AudioContext = window.AudioContext || window.webkitAudioContext;
      audioCtx = new AudioContext();
    }
    if (audioCtx.state === 'suspended') {
      audioCtx.resume();
    }
    return audioCtx;
  }

  // Sound Synthesizer for Step Taps
  function playClickSound() {
    if (!state.soundEnabled) return;
    try {
      const ctx = getAudioContext();
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();

      switch (state.soundPreset) {
        case 'crystal':
          osc.type = 'triangle';
          osc.frequency.setValueAtTime(1200, ctx.currentTime);
          osc.frequency.exponentialRampToValueAtTime(600, ctx.currentTime + 0.05);
          gain.gain.setValueAtTime(0.2, ctx.currentTime);
          gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.05);
          break;

        case 'metal':
          osc.type = 'sawtooth';
          osc.frequency.setValueAtTime(800, ctx.currentTime);
          osc.frequency.exponentialRampToValueAtTime(250, ctx.currentTime + 0.04);
          gain.gain.setValueAtTime(0.12, ctx.currentTime);
          gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.04);
          break;

        case 'beep':
          osc.type = 'sine';
          osc.frequency.setValueAtTime(880, ctx.currentTime);
          gain.gain.setValueAtTime(0.1, ctx.currentTime);
          gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.03);
          break;

        case 'wood':
        default:
          osc.type = 'sine';
          osc.frequency.setValueAtTime(450, ctx.currentTime);
          osc.frequency.exponentialRampToValueAtTime(120, ctx.currentTime + 0.04);
          gain.gain.setValueAtTime(0.18, ctx.currentTime);
          gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.04);
          break;
      }

      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start();
      osc.stop(ctx.currentTime + 0.05);
    } catch (e) {
      console.warn("Audio play error", e);
    }
  }

  // Synthesize Selected Completion Sound Preset
  function playCompletionChime() {
    if (!state.soundEnabled) return;
    if (state.completionSoundPreset === 'silent') return;

    try {
      const ctx = getAudioContext();

      switch (state.completionSoundPreset) {
        case 'fanfare': {
          // Grand Fanfare Arpeggio: C5 - G5 - C6 - E6
          const fanfareNotes = [523.25, 698.46, 783.99, 1046.50, 1318.51];
          fanfareNotes.forEach((freq, idx) => {
            const osc = ctx.createOscillator();
            const gain = ctx.createGain();
            osc.type = 'triangle';
            osc.frequency.value = freq;

            const startTime = ctx.currentTime + idx * 0.09;
            gain.gain.setValueAtTime(0.28, startTime);
            gain.gain.exponentialRampToValueAtTime(0.001, startTime + 0.7);

            osc.connect(gain);
            gain.connect(ctx.destination);
            osc.start(startTime);
            osc.stop(startTime + 0.7);
          });
          break;
        }

        case 'harp': {
          // Gentle Harp Cascading Chords
          const harpNotes = [440, 554.37, 659.25, 880, 1108.73];
          harpNotes.forEach((freq, idx) => {
            const osc = ctx.createOscillator();
            const gain = ctx.createGain();
            osc.type = 'sine';
            osc.frequency.value = freq;

            const startTime = ctx.currentTime + idx * 0.07;
            gain.gain.setValueAtTime(0.22, startTime);
            gain.gain.exponentialRampToValueAtTime(0.001, startTime + 0.8);

            osc.connect(gain);
            gain.connect(ctx.destination);
            osc.start(startTime);
            osc.stop(startTime + 0.8);
          });
          break;
        }

        case 'bowl': {
          // Deep Zen Meditation Bowl / Gong
          const osc1 = ctx.createOscillator();
          const osc2 = ctx.createOscillator();
          const gain = ctx.createGain();

          osc1.type = 'sine';
          osc1.frequency.setValueAtTime(216, ctx.currentTime);

          osc2.type = 'triangle';
          osc2.frequency.setValueAtTime(432, ctx.currentTime);

          gain.gain.setValueAtTime(0.35, ctx.currentTime);
          gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 1.6);

          osc1.connect(gain);
          osc2.connect(gain);
          gain.connect(ctx.destination);

          osc1.start();
          osc2.start();
          osc1.stop(ctx.currentTime + 1.6);
          osc2.stop(ctx.currentTime + 1.6);
          break;
        }

        case 'knock': {
          // Warm Double Knock
          [0, 0.12].forEach(delay => {
            const osc = ctx.createOscillator();
            const gain = ctx.createGain();
            osc.type = 'sine';
            osc.frequency.setValueAtTime(320, ctx.currentTime + delay);
            osc.frequency.exponentialRampToValueAtTime(80, ctx.currentTime + delay + 0.08);

            gain.gain.setValueAtTime(0.3, ctx.currentTime + delay);
            gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + delay + 0.08);

            osc.connect(gain);
            gain.connect(ctx.destination);
            osc.start(ctx.currentTime + delay);
            osc.stop(ctx.currentTime + delay + 0.08);
          });
          break;
        }

        case 'bell':
        default: {
          // Classic Golden Bell Ascending
          const bellNotes = [523.25, 659.25, 783.99, 1046.50];
          bellNotes.forEach((freq, idx) => {
            const osc = ctx.createOscillator();
            const gain = ctx.createGain();
            osc.type = 'triangle';
            osc.frequency.value = freq;

            const startTime = ctx.currentTime + idx * 0.1;
            gain.gain.setValueAtTime(0.25, startTime);
            gain.gain.exponentialRampToValueAtTime(0.001, startTime + 0.6);

            osc.connect(gain);
            gain.connect(ctx.destination);
            osc.start(startTime);
            osc.stop(startTime + 0.6);
          });
          break;
        }
      }
    } catch (e) {
      console.warn("Completion chime audio error", e);
    }
  }

  // Trigger Vibration
  function triggerHaptic(customPattern = null) {
    if (!state.vibrationEnabled) return;
    if (!('vibrate' in navigator)) return;

    if (customPattern) {
      navigator.vibrate(customPattern);
      return;
    }

    switch (state.vibrationIntensity) {
      case 'light':
        navigator.vibrate(20);
        break;
      case 'strong':
        navigator.vibrate(70);
        break;
      case 'double':
        navigator.vibrate([25, 40, 25]);
        break;
      case 'medium':
      default:
        navigator.vibrate(40);
        break;
    }
  }

  // Save Helpers
  function saveSettings() {
    localStorage.setItem('subha_vibration', JSON.stringify(state.vibrationEnabled));
    localStorage.setItem('subha_vib_intensity', state.vibrationIntensity);
    localStorage.setItem('subha_sound', JSON.stringify(state.soundEnabled));
    localStorage.setItem('subha_sound_preset', state.soundPreset);
    localStorage.setItem('subha_completion_preset', state.completionSoundPreset);
    localStorage.setItem('subha_auto_advance', JSON.stringify(state.autoAdvance));
    localStorage.setItem('subha_theme', state.theme);
  }

  function saveStats() {
    localStorage.setItem('subha_today_count', state.todayCount.toString());
    localStorage.setItem('subha_total_count', state.totalCount.toString());
    localStorage.setItem('subha_last_date', state.lastActiveDate);
    localStorage.setItem('subha_streak', state.streakDays.toString());
  }

  function saveActiveState() {
    localStorage.setItem('subha_active_group', state.activeGroupId);
    localStorage.setItem('subha_active_dhikr_idx', state.activeDhikrIndex.toString());
    localStorage.setItem('subha_current_count', state.currentCount.toString());
  }

  function saveCustomGroups() {
    localStorage.setItem('subha_custom_groups', JSON.stringify(state.customGroups));
  }

  function saveUserCustomAthkar() {
    localStorage.setItem('subha_custom_library', JSON.stringify(state.userCustomAthkar));
  }

  function getAllGroups() {
    return [...PRESET_GROUPS, ...state.customGroups];
  }

  function getActiveGroup() {
    const all = getAllGroups();
    return all.find(g => g.id === state.activeGroupId) || PRESET_GROUPS[0];
  }

  function getActiveDhikrItem() {
    const group = getActiveGroup();
    if (!group.items || group.items.length === 0) {
      return { id: "custom", text: "سُبْحَانَ اللَّهِ", target: 33 };
    }
    const idx = Math.min(state.activeDhikrIndex, group.items.length - 1);
    const item = group.items[idx];
    
    const fullLib = getFullLibrary();
    const libMatch = fullLib.find(l => l.id === item.id);
    return {
      ...item,
      virtue: item.virtue || (libMatch ? libMatch.virtue : "ذكر عظيم ورطوب لسان بذكر الله"),
      category: item.category || (libMatch ? libMatch.category : "أذكار")
    };
  }

  // DOM Elements
  const activeGroupTitleEl = document.getElementById('active-group-title');
  const activeGroupSubEl = document.getElementById('active-group-sub');
  const activeGroupIconEl = document.getElementById('active-group-icon');

  const dhikrCategoryTagEl = document.getElementById('dhikr-category-tag');
  const dhikrTextDisplayEl = document.getElementById('dhikr-text-display');
  const dhikrVirtueHintEl = document.getElementById('dhikr-virtue-hint');

  const counterNumberEl = document.getElementById('counter-number');
  const counterTargetLabelEl = document.getElementById('counter-target-label');
  const ringProgressEl = document.getElementById('ring-progress');
  const counterRingWrapperEl = document.getElementById('counter-ring-wrapper');

  const statTodayEl = document.getElementById('stat-today');
  const statTotalEl = document.getElementById('stat-total');
  const statStreakEl = document.getElementById('stat-streak');

  const toggleVibBtn = document.getElementById('btn-toggle-vib');
  const toggleSndBtn = document.getElementById('btn-toggle-snd');
  const toggleAutoBtn = document.getElementById('btn-toggle-auto');
  const resetBtn = document.getElementById('btn-reset-counter');

  const navItems = document.querySelectorAll('.nav-item');
  const tabContents = document.querySelectorAll('.tab-content');

  const settingsModal = document.getElementById('modal-settings');
  const celebrationModal = document.getElementById('modal-celebration');
  const groupEditorModal = document.getElementById('modal-group-editor');
  const addDhikrModal = document.getElementById('modal-add-library-dhikr');

  // Render Functions
  function renderCounterScreen() {
    const group = getActiveGroup();
    const item = getActiveDhikrItem();

    if (activeGroupTitleEl) activeGroupTitleEl.textContent = group.title;
    if (activeGroupSubEl) activeGroupSubEl.textContent = `الذكر ${state.activeDhikrIndex + 1} من ${group.items.length}`;
    if (activeGroupIconEl) activeGroupIconEl.textContent = group.icon || "📿";

    if (dhikrCategoryTagEl) dhikrCategoryTagEl.textContent = item.category || "أذكار";
    if (dhikrTextDisplayEl) dhikrTextDisplayEl.textContent = item.text;
    if (dhikrVirtueHintEl) dhikrVirtueHintEl.textContent = item.virtue || "";

    if (counterNumberEl) counterNumberEl.textContent = state.currentCount;
    const target = item.target || 33;
    if (counterTargetLabelEl) {
      counterTargetLabelEl.textContent = target > 0 ? `الهدف: ${target}` : "هدف مفتوح";
    }

    if (ringProgressEl) {
      const circumference = 691;
      if (target > 0) {
        const percent = Math.min(state.currentCount / target, 1);
        const offset = circumference - (percent * circumference);
        ringProgressEl.style.strokeDashoffset = offset;
      } else {
        ringProgressEl.style.strokeDashoffset = 0;
      }
    }

    if (toggleVibBtn) toggleVibBtn.classList.toggle('active', state.vibrationEnabled);
    if (toggleSndBtn) toggleSndBtn.classList.toggle('active', state.soundEnabled);
    if (toggleAutoBtn) toggleAutoBtn.classList.toggle('active', state.autoAdvance);
  }

  function renderStatsScreen() {
    if (statTodayEl) statTodayEl.textContent = state.todayCount.toLocaleString('ar-EG');
    if (statTotalEl) statTotalEl.textContent = state.totalCount.toLocaleString('ar-EG');
    if (statStreakEl) statStreakEl.textContent = state.streakDays.toLocaleString('ar-EG');
  }

  function renderGroupsScreen() {
    const presetContainer = document.getElementById('preset-groups-list');
    const customContainer = document.getElementById('custom-groups-list');
    if (!presetContainer) return;

    presetContainer.innerHTML = '';
    PRESET_GROUPS.forEach(g => {
      const isSelected = g.id === state.activeGroupId;
      const el = document.createElement('div');
      el.className = `group-card-item ${isSelected ? 'selected-active' : ''}`;
      el.innerHTML = `
        <div class="group-item-left">
          <div class="group-avatar">${g.icon}</div>
          <div>
            <div class="group-details-title">${g.title}</div>
            <div class="group-details-desc">${g.description}</div>
          </div>
        </div>
        <div class="group-count-pill">${g.items.length} أذكار</div>
      `;
      el.addEventListener('click', () => {
        state.activeGroupId = g.id;
        state.activeDhikrIndex = 0;
        state.currentCount = 0;
        saveActiveState();
        renderCounterScreen();
        switchTab('tab-counter');
      });
      presetContainer.appendChild(el);
    });

    if (customContainer) {
      customContainer.innerHTML = '';
      if (state.customGroups.length === 0) {
        customContainer.innerHTML = `<div style="text-align:center; color: var(--text-muted); font-size:0.85rem; padding:16px;">لا توجد مجموعات مخصصة حتى الآن. أضف مجموعتك الخاصة!</div>`;
      } else {
        state.customGroups.forEach((g, idx) => {
          const isSelected = g.id === state.activeGroupId;
          const el = document.createElement('div');
          el.className = `group-card-item ${isSelected ? 'selected-active' : ''}`;
          el.innerHTML = `
            <div class="group-item-left">
              <div class="group-avatar">${g.icon || '📿'}</div>
              <div>
                <div class="group-details-title">${g.title}</div>
                <div class="group-details-desc">${g.items.length} أذكار مخصصة</div>
              </div>
            </div>
            <div style="display:flex; gap:6px; align-items:center;">
              <button class="sm-btn btn-delete-custom" data-idx="${idx}">حذف</button>
              <div class="group-count-pill">مخصصة</div>
            </div>
          `;
          el.addEventListener('click', (e) => {
            if (e.target.classList.contains('btn-delete-custom')) {
              e.stopPropagation();
              state.customGroups.splice(idx, 1);
              saveCustomGroups();
              if (state.activeGroupId === g.id) {
                state.activeGroupId = PRESET_GROUPS[0].id;
                state.activeDhikrIndex = 0;
                state.currentCount = 0;
                saveActiveState();
              }
              renderGroupsScreen();
              return;
            }
            state.activeGroupId = g.id;
            state.activeDhikrIndex = 0;
            state.currentCount = 0;
            saveActiveState();
            renderCounterScreen();
            switchTab('tab-counter');
          });
          customContainer.appendChild(el);
        });
      }
    }
  }

  function renderLibraryScreen(query = '') {
    const libraryContainer = document.getElementById('library-list');
    if (!libraryContainer) return;

    libraryContainer.innerHTML = '';
    const fullLib = getFullLibrary();
    const filtered = fullLib.filter(item => 
      item.text.includes(query) || 
      item.category.includes(query) || 
      (item.virtue && item.virtue.includes(query))
    );

    filtered.forEach(item => {
      const card = document.createElement('div');
      card.className = 'library-item-card';
      card.innerHTML = `
        <div class="library-item-header">
          <span class="dhikr-category-tag">${item.category}</span>
          <span style="font-size:0.8rem; color:var(--gold-main); font-weight:700;">الهدف: ${item.defaultTarget || 33}</span>
        </div>
        <div class="library-item-text">${item.text}</div>
        ${item.virtue ? `<div class="library-item-virtue">${item.virtue}</div>` : ''}
        <div class="library-item-actions">
          <button class="sm-btn sm-btn-gold btn-start-dhikr">تسبيح هذا الذكر الآن</button>
        </div>
      `;

      card.querySelector('.btn-start-dhikr').addEventListener('click', () => {
        const tempGroup = {
          id: `temp_${Date.now()}`,
          title: item.category,
          icon: "📿",
          description: "ذكر من المكتبة",
          items: [{ id: item.id, text: item.text, target: item.defaultTarget || 33, virtue: item.virtue, category: item.category }]
        };
        state.customGroups.unshift(tempGroup);
        saveCustomGroups();
        state.activeGroupId = tempGroup.id;
        state.activeDhikrIndex = 0;
        state.currentCount = 0;
        saveActiveState();
        renderCounterScreen();
        switchTab('tab-counter');
      });

      libraryContainer.appendChild(card);
    });
  }

  // Increment Counter
  function incrementCounter(e) {
    const group = getActiveGroup();
    const item = getActiveDhikrItem();
    const target = item.target || 33;

    state.currentCount += 1;
    state.todayCount += 1;
    state.totalCount += 1;

    saveActiveState();
    saveStats();

    triggerHaptic();
    playClickSound();

    if (e && counterRingWrapperEl) {
      const rect = counterRingWrapperEl.getBoundingClientRect();
      const circle = document.createElement('span');
      circle.className = 'ripple-effect';
      const size = Math.max(rect.width, rect.height);
      circle.style.width = circle.style.height = `${size}px`;
      circle.style.left = `${(e.clientX || rect.left + rect.width / 2) - rect.left - size / 2}px`;
      circle.style.top = `${(e.clientY || rect.top + rect.height / 2) - rect.top - size / 2}px`;
      counterRingWrapperEl.appendChild(circle);
      setTimeout(() => circle.remove(), 400);
    }

    renderCounterScreen();

    if (target > 0 && state.currentCount >= target) {
      handleTargetReached(group, item);
    }
  }

  function handleTargetReached(group, item) {
    triggerHaptic([100, 100, 200, 100, 300]);
    playCompletionChime();

    const isLastDhikrInGroup = state.activeDhikrIndex >= group.items.length - 1;

    if (state.autoAdvance) {
      if (!isLastDhikrInGroup) {
        setTimeout(() => {
          state.activeDhikrIndex += 1;
          state.currentCount = 0;
          saveActiveState();
          renderCounterScreen();
        }, 600);
      } else {
        showCelebrationModal(group.title, true);
      }
    } else {
      showCelebrationModal(item.text, isLastDhikrInGroup);
    }
  }

  function showCelebrationModal(titleText, isGroupFinished) {
    if (!celebrationModal) return;
    const celTitle = document.getElementById('celebration-title');
    const celSub = document.getElementById('celebration-sub');

    if (celTitle) {
      celTitle.textContent = isGroupFinished ? `مبارك! أتممت ${titleText}` : `أتممت الهدف لـ: ${titleText}`;
    }
    if (celSub) {
      celSub.textContent = isGroupFinished ? "تقبل الله طاعتك وجعلها في ميزان حسناتك" : "واصل التسبيح بالذكر التالي أو أعد الكرّة";
    }

    celebrationModal.classList.add('active');
  }

  function switchTab(targetTabId) {
    navItems.forEach(item => {
      item.classList.toggle('active', item.dataset.tab === targetTabId);
    });
    tabContents.forEach(tab => {
      tab.classList.toggle('active', tab.id === targetTabId);
    });

    if (targetTabId === 'tab-counter') renderCounterScreen();
    if (targetTabId === 'tab-groups') renderGroupsScreen();
    if (targetTabId === 'tab-library') renderLibraryScreen();
    if (targetTabId === 'tab-stats') renderStatsScreen();
  }

  navItems.forEach(item => {
    item.addEventListener('click', () => {
      switchTab(item.dataset.tab);
    });
  });

  if (counterRingWrapperEl) {
    counterRingWrapperEl.addEventListener('pointerdown', (e) => {
      e.preventDefault();
      incrementCounter(e);
    });
  }

  if (activeGroupBarEl = document.getElementById('active-group-bar')) {
    activeGroupBarEl.addEventListener('click', () => switchTab('tab-groups'));
  }

  // Toolbar Actions
  if (toggleVibBtn) {
    toggleVibBtn.addEventListener('click', () => {
      state.vibrationEnabled = !state.vibrationEnabled;
      saveSettings();
      triggerHaptic();
      renderCounterScreen();
    });
  }

  if (toggleSndBtn) {
    toggleSndBtn.addEventListener('click', () => {
      state.soundEnabled = !state.soundEnabled;
      saveSettings();
      playClickSound();
      renderCounterScreen();
    });
  }

  if (toggleAutoBtn) {
    toggleAutoBtn.addEventListener('click', () => {
      state.autoAdvance = !state.autoAdvance;
      saveSettings();
      renderCounterScreen();
    });
  }

  if (resetBtn) {
    resetBtn.addEventListener('click', () => {
      if (confirm('هل تريد إعادة ضبط العداد للذكر الحالي؟')) {
        state.currentCount = 0;
        saveActiveState();
        renderCounterScreen();
      }
    });
  }

  // Library Search Filter
  const searchInput = document.getElementById('library-search-input');
  if (searchInput) {
    searchInput.addEventListener('input', (e) => {
      renderLibraryScreen(e.target.value.trim());
    });
  }

  // Open Add Dhikr Modal
  const openAddDhikrBtn = document.getElementById('btn-open-add-dhikr-modal');
  const closeAddDhikrBtn = document.getElementById('btn-close-add-dhikr');
  const saveNewDhikrBtn = document.getElementById('btn-save-new-library-dhikr');

  if (openAddDhikrBtn && addDhikrModal) {
    openAddDhikrBtn.addEventListener('click', () => addDhikrModal.classList.add('active'));
  }
  if (closeAddDhikrBtn && addDhikrModal) {
    closeAddDhikrBtn.addEventListener('click', () => addDhikrModal.classList.remove('active'));
  }
  if (saveNewDhikrBtn) {
    saveNewDhikrBtn.addEventListener('click', () => {
      const textInput = document.getElementById('add-dhikr-text');
      const catInput = document.getElementById('add-dhikr-category');
      const virtueInput = document.getElementById('add-dhikr-virtue');
      const targetInput = document.getElementById('add-dhikr-target');

      const text = textInput ? textInput.value.trim() : '';
      if (!text) {
        alert('يرجى كتابة نص الذكر');
        return;
      }

      const newDhikr = {
        id: `custom_lib_${Date.now()}`,
        text: text,
        category: catInput ? catInput.value.trim() || 'أذكار' : 'أذكار',
        virtue: virtueInput ? virtueInput.value.trim() || '' : '',
        defaultTarget: parseInt(targetInput ? targetInput.value : '33', 10) || 33
      };

      state.userCustomAthkar.unshift(newDhikr);
      saveUserCustomAthkar();

      if (textInput) textInput.value = '';
      if (virtueInput) virtueInput.value = '';

      addDhikrModal.classList.remove('active');
      renderLibraryScreen();
    });
  }

  // Settings Modal & Options
  const openSettingsBtn = document.getElementById('btn-open-settings');
  const closeSettingsBtn = document.getElementById('btn-close-settings');
  if (openSettingsBtn && settingsModal) {
    openSettingsBtn.addEventListener('click', () => settingsModal.classList.add('active'));
  }
  if (closeSettingsBtn && settingsModal) {
    closeSettingsBtn.addEventListener('click', () => settingsModal.classList.remove('active'));
  }

  // Theme Buttons
  document.querySelectorAll('.theme-pill-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      applyTheme(btn.dataset.theme);
    });
  });

  // Settings Form Inputs Binding
  const setVibCheck = document.getElementById('setting-vib-check');
  const setVibIntensity = document.getElementById('setting-vib-intensity');
  const setSndCheck = document.getElementById('setting-snd-check');
  const setSoundPreset = document.getElementById('setting-sound-preset');
  const setCompletionPreset = document.getElementById('setting-completion-preset');
  const setAutoCheck = document.getElementById('setting-auto-check');

  if (setVibCheck) {
    setVibCheck.checked = state.vibrationEnabled;
    setVibCheck.addEventListener('change', (e) => {
      state.vibrationEnabled = e.target.checked;
      saveSettings();
      renderCounterScreen();
    });
  }
  if (setVibIntensity) {
    setVibIntensity.value = state.vibrationIntensity;
    setVibIntensity.addEventListener('change', (e) => {
      state.vibrationIntensity = e.target.value;
      saveSettings();
      triggerHaptic();
    });
  }
  if (setSndCheck) {
    setSndCheck.checked = state.soundEnabled;
    setSndCheck.addEventListener('change', (e) => {
      state.soundEnabled = e.target.checked;
      saveSettings();
      renderCounterScreen();
    });
  }
  if (setSoundPreset) {
    setSoundPreset.value = state.soundPreset;
    setSoundPreset.addEventListener('change', (e) => {
      state.soundPreset = e.target.value;
      saveSettings();
      playClickSound();
    });
  }
  if (setCompletionPreset) {
    setCompletionPreset.value = state.completionSoundPreset;
    setCompletionPreset.addEventListener('change', (e) => {
      state.completionSoundPreset = e.target.value;
      saveSettings();
      playCompletionChime(); // Live audio preview on select
    });
  }
  if (setAutoCheck) {
    setAutoCheck.checked = state.autoAdvance;
    setAutoCheck.addEventListener('change', (e) => {
      state.autoAdvance = e.target.checked;
      saveSettings();
      renderCounterScreen();
    });
  }

  // Celebration Modal Close
  const closeCelebrationBtn = document.getElementById('btn-close-celebration');
  const nextDhikrBtn = document.getElementById('btn-next-dhikr');
  if (closeCelebrationBtn && celebrationModal) {
    closeCelebrationBtn.addEventListener('click', () => celebrationModal.classList.remove('active'));
  }
  if (nextDhikrBtn && celebrationModal) {
    nextDhikrBtn.addEventListener('click', () => {
      celebrationModal.classList.remove('active');
      const group = getActiveGroup();
      if (state.activeDhikrIndex < group.items.length - 1) {
        state.activeDhikrIndex += 1;
      } else {
        state.activeDhikrIndex = 0;
      }
      state.currentCount = 0;
      saveActiveState();
      renderCounterScreen();
    });
  }

  // Custom Group Creation Form
  const btnCreateGroup = document.getElementById('btn-create-group');
  const btnSaveGroup = document.getElementById('btn-save-group-modal');
  const btnCloseGroupEditor = document.getElementById('btn-close-group-editor');

  if (btnCreateGroup && groupEditorModal) {
    btnCreateGroup.addEventListener('click', () => {
      groupEditorModal.classList.add('active');
      const checklistContainer = document.getElementById('group-athkar-select-list');
      if (checklistContainer) {
        checklistContainer.innerHTML = '';
        const fullLib = getFullLibrary();
        fullLib.forEach(item => {
          const div = document.createElement('div');
          div.style.display = 'flex';
          div.style.alignItems = 'center';
          div.style.justifyContent = 'space-between';
          div.style.gap = '8px';
          div.style.padding = '8px 0';
          div.style.borderBottom = '1px solid rgba(255,255,255,0.08)';
          div.innerHTML = `
            <input type="checkbox" id="chk_${item.id}" value="${item.id}" style="width:18px; height:18px; accent-color: var(--gold-main)">
            <label for="chk_${item.id}" style="flex:1; font-size:0.9rem; font-family: var(--font-quran);">${item.text}</label>
            <input type="number" id="target_${item.id}" value="${item.defaultTarget || 33}" min="1" max="9999" style="width:60px; padding:4px; border-radius:6px; border:1px solid rgba(255,255,255,0.2); background:rgba(0,0,0,0.4); color:var(--text-main); text-align:center;">
          `;
          checklistContainer.appendChild(div);
        });
      }
    });
  }

  if (btnCloseGroupEditor && groupEditorModal) {
    btnCloseGroupEditor.addEventListener('click', () => groupEditorModal.classList.remove('active'));
  }

  if (btnSaveGroup) {
    btnSaveGroup.addEventListener('click', () => {
      const titleInput = document.getElementById('custom-group-name');
      const iconInput = document.getElementById('custom-group-icon');
      const title = titleInput ? titleInput.value.trim() : '';
      const icon = iconInput ? iconInput.value.trim() : '📿';

      if (!title) {
        alert('يرجى إدخال اسم المجموعة المخصصة');
        return;
      }

      const selectedItems = [];
      const fullLib = getFullLibrary();
      fullLib.forEach(item => {
        const chk = document.getElementById(`chk_${item.id}`);
        const tgt = document.getElementById(`target_${item.id}`);
        if (chk && chk.checked) {
          selectedItems.push({
            id: item.id,
            text: item.text,
            target: parseInt(tgt ? tgt.value : (item.defaultTarget || 33), 10) || 33,
            virtue: item.virtue,
            category: item.category
          });
        }
      });

      if (selectedItems.length === 0) {
        alert('يرجى اختيار ذكر واحد على الأقل للمجموعة');
        return;
      }

      const newGroup = {
        id: `custom_${Date.now()}`,
        title: title,
        icon: icon || '📿',
        description: `${selectedItems.length} أذكار مخصصة`,
        isPreset: false,
        items: selectedItems
      };

      state.customGroups.push(newGroup);
      saveCustomGroups();

      if (titleInput) titleInput.value = '';
      groupEditorModal.classList.remove('active');
      renderGroupsScreen();
    });
  }

  // PWA Install Prompt handling
  const pwaInstallBanner = document.getElementById('pwa-install-banner');
  const btnBannerInstall = document.getElementById('btn-banner-install');

  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    state.deferredInstallPrompt = e;
    if (pwaInstallBanner) pwaInstallBanner.style.display = 'flex';
  });

  if (btnBannerInstall) {
    btnBannerInstall.addEventListener('click', async () => {
      if (state.deferredInstallPrompt) {
        state.deferredInstallPrompt.prompt();
        const { outcome } = await state.deferredInstallPrompt.userChoice;
        if (outcome === 'accepted') {
          if (pwaInstallBanner) pwaInstallBanner.style.display = 'none';
        }
        state.deferredInstallPrompt = null;
      } else {
        alert('لتثبيت السبحة على هاتفك للأندرويد:\n1. اضغط على قائمة الخيارات (⋮) في أعلى المتصفح.\n2. اختر "التثبيت في الشاشة الرئيسية" أو "Install App".');
      }
    });
  }

  // Initialize Default View
  renderCounterScreen();
});
