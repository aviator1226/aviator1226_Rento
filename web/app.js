(() => {
  'use strict';

  const STORAGE_KEYS = {
    POSTS: 'rento_web_posts_v1',
    PROFILE: 'rento_web_profile_v1'
  };

  const TYPE_LABELS = {
    MKAN: 'Mkan',
    APARTMENT: 'Apartment',
    DUKAN: 'Dukan'
  };

  const TYPE_ICONS = {
    MKAN: '🏠',
    APARTMENT: '🏢',
    DUKAN: '🏪'
  };

  const TIMEZONE_TO_ISO = {
    'Asia/Karachi': 'PK',
    'Asia/Dubai': 'AE',
    'Asia/Riyadh': 'SA',
    'Asia/Qatar': 'QA',
    'Asia/Bahrain': 'BH',
    'Asia/Kuwait': 'KW',
    'Asia/Muscat': 'OM',
    'Asia/Kolkata': 'IN',
    'Asia/Calcutta': 'IN',
    'Asia/Dhaka': 'BD',
    'Europe/London': 'GB',
    'America/New_York': 'US',
    'America/Los_Angeles': 'US',
    'America/Chicago': 'US',
    'America/Toronto': 'CA',
    'Europe/Istanbul': 'TR',
    'Asia/Kuala_Lumpur': 'MY'
  };

  const state = {
    countries: [],
    posts: [],
    profile: loadProfile(),
    filter: {
      searchQuery: '',
      propertyType: '',
      countryName: '',
      city: '',
      sortOrder: 'RELEVANCE_NEWEST'
    },
    locality: {
      countryName: '',
      countryIso: '',
      countryFlag: '🌍',
      city: '',
      area: '',
      latitude: null,
      longitude: null,
      sourceLabel: 'Detecting…',
      isReady: false
    },
    form: {
      editingPostId: null,
      propertyType: 'MKAN',
      countryName: 'Pakistan',
      countryIso2: 'PK',
      countryFlag: '🇵🇰',
      dialCode: '+92',
      currencyCode: 'PKR',
      currencySymbol: 'Rs',
      latitude: null,
      longitude: null,
      imageDataUrls: []
    },
    deferredInstallPrompt: null
  };

  // --- Utilities ---
  function escapeHtml(value) {
    return String(value ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function formatPrice(amount, currencyCode, currencySymbol) {
    const num = Number(amount) || 0;
    return `${currencyCode} ${currencySymbol}${Math.round(num).toLocaleString('en-US')}`;
  }

  function haversineKm(lat1, lon1, lat2, lon2) {
    const r = 6371.0;
    const toRad = (deg) => (deg * Math.PI) / 180;
    const dLat = toRad(lat2 - lat1);
    const dLon = toRad(lon2 - lon1);
    const a =
      Math.sin(dLat / 2) * Math.sin(dLat / 2) +
      Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
    return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  }

  function extractCityFromTimeZone(tzId) {
    const cityPart = (tzId || '').split('/').pop().replace(/_/g, ' ').trim();
    if (!cityPart) return '';
    if (cityPart.toLowerCase() === 'calcutta') return 'Kolkata';
    if (cityPart.toLowerCase() === 'utc' || cityPart.toLowerCase() === 'gmt') return '';
    return cityPart;
  }

  function findCountry(query) {
    const q = (query || '').trim().toLowerCase();
    if (!q) return null;
    return (
      state.countries.find((c) => c.name.toLowerCase() === q || c.iso2.toLowerCase() === q) ||
      state.countries.find((c) => c.name.toLowerCase().includes(q)) ||
      null
    );
  }

  function defaultImageForType(type) {
    if (type === 'APARTMENT') return '/assets/img_apartment_sample.jpg';
    if (type === 'DUKAN') return '/assets/img_shop_sample.jpg';
    return '/assets/img_house_sample.jpg';
  }

  function showToast(message) {
    const toast = document.getElementById('toast');
    if (!toast) return;
    toast.textContent = message;
    toast.classList.remove('hidden');
    clearTimeout(showToast._timer);
    showToast._timer = setTimeout(() => {
      toast.classList.add('hidden');
    }, 3200);
  }

  // --- Persistence ---
  function loadProfile() {
    const fallback = {
      fullName: 'Rento User',
      phone: '+92',
      whatsapp: '+92',
      country: 'Pakistan',
      city: 'Lahore',
      avatarUrl: '/assets/ic_rental_logo.jpg'
    };
    try {
      const raw = localStorage.getItem(STORAGE_KEYS.PROFILE);
      return raw ? { ...fallback, ...JSON.parse(raw) } : fallback;
    } catch {
      return fallback;
    }
  }

  function saveProfile(profile) {
    state.profile = profile;
    try {
      localStorage.setItem(STORAGE_KEYS.PROFILE, JSON.stringify(profile));
    } catch {
      showToast('Storage full — could not save profile image.');
    }
  }

  function getSeedPosts() {
    const now = Date.now();
    return [
      {
        id: 'seed-1',
        title: 'Luxury 4-Bedroom Family Mkan with Lawn',
        propertyType: 'MKAN',
        country: 'Pakistan',
        countryFlag: '🇵🇰',
        city: 'Lahore',
        area: 'DHA Phase 6',
        currencyCode: 'PKR',
        currencySymbol: 'Rs',
        price: 145000,
        description: 'Brand new 1-Kanal corner house with solar backup, car porch, and modern kitchen near park.',
        phoneNumber: '+923001234567',
        whatsappNumber: '+923001234567',
        images: ['/assets/img_house_sample.jpg'],
        ownerName: 'Hassan Raza',
        isMine: false,
        latitude: 31.4697,
        longitude: 74.4426,
        viewsCount: 0,
        likesCount: 0,
        isLiked: false,
        comments: [],
        updatedAt: now - 300000
      },
      {
        id: 'seed-2',
        title: 'Skyline 2-Bed Furnished Apartment',
        propertyType: 'APARTMENT',
        country: 'United Arab Emirates',
        countryFlag: '🇦🇪',
        city: 'Dubai',
        area: 'Business Bay',
        currencyCode: 'AED',
        currencySymbol: 'AED',
        price: 9500,
        description: 'Bright high-floor apartment with balcony canal view, gym, pool, and 24/7 security.',
        phoneNumber: '+971501234567',
        whatsappNumber: '+971501234567',
        images: ['/assets/img_apartment_sample.jpg'],
        ownerName: 'Al Noor Properties',
        isMine: false,
        latitude: 25.1865,
        longitude: 55.2744,
        viewsCount: 0,
        likesCount: 0,
        isLiked: false,
        comments: [],
        updatedAt: now - 200000
      },
      {
        id: 'seed-3',
        title: 'Main Road Corner Commercial Dukan',
        propertyType: 'DUKAN',
        country: 'Pakistan',
        countryFlag: '🇵🇰',
        city: 'Karachi',
        area: 'Gulshan-e-Iqbal Block 13D',
        currencyCode: 'PKR',
        currencySymbol: 'Rs',
        price: 65000,
        description: 'High footfall ground-floor shop ideal for pharmacy, mart, mobile store, or boutique.',
        phoneNumber: '+923211234567',
        whatsappNumber: '+923211234567',
        images: ['/assets/img_shop_sample.jpg'],
        ownerName: 'Bilal Traders',
        isMine: false,
        latitude: 24.918,
        longitude: 67.0971,
        viewsCount: 0,
        likesCount: 0,
        isLiked: false,
        comments: [],
        updatedAt: now - 100000
      }
    ];
  }

  function normalizePostEngagement(post) {
    return {
      ...post,
      viewsCount: Number(post.viewsCount) || 0,
      likesCount: Number(post.likesCount) || 0,
      isLiked: Boolean(post.isLiked),
      comments: Array.isArray(post.comments) ? post.comments : []
    };
  }

  function loadPosts() {
    try {
      const raw = localStorage.getItem(STORAGE_KEYS.POSTS);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (Array.isArray(parsed) && parsed.length > 0) {
          return parsed.map(normalizePostEngagement);
        }
      }
    } catch {
      // ignore
    }
    const seed = getSeedPosts();
    savePosts(seed);
    return seed;
  }

  function savePosts(posts) {
    state.posts = posts;
    try {
      localStorage.setItem(STORAGE_KEYS.POSTS, JSON.stringify(posts));
    } catch {
      showToast('Browser storage full — try removing old photos.');
    }
  }

  function formatCompactCount(n) {
    const num = Number(n) || 0;
    if (num >= 1000000) return `${(num / 1000000).toFixed(1).replace(/\.0$/, '')}M`;
    if (num >= 1000) return `${(num / 1000).toFixed(1).replace(/\.0$/, '')}K`;
    return String(num);
  }

  function formatCommentTime(ts) {
    const diffSec = Math.max(0, Math.floor((Date.now() - (Number(ts) || Date.now())) / 1000));
    if (diffSec < 60) return 'Just now';
    if (diffSec < 3600) return `${Math.floor(diffSec / 60)}m ago`;
    if (diffSec < 86400) return `${Math.floor(diffSec / 3600)}h ago`;
    return new Date(ts).toLocaleDateString();
  }

  function syncCardEngagementDom(post) {
    const card = document.querySelector(`.post-card[data-post-id="${CSS.escape(post.id)}"]`);
    if (!card) return;
    const likeBtn = card.querySelector('[data-like-id]');
    if (likeBtn) {
      likeBtn.classList.toggle('liked', Boolean(post.isLiked));
      likeBtn.innerHTML = `${post.isLiked ? '❤️' : '🤍'} <span>${formatCompactCount(post.likesCount)}</span>`;
    }
    const commentBtn = card.querySelector('[data-comment-id]');
    if (commentBtn) {
      const cCount = Array.isArray(post.comments) ? post.comments.length : 0;
      commentBtn.innerHTML = `💬 <span>${formatCompactCount(cCount)}</span>`;
    }
    const viewsEl = card.querySelector('[data-views-id]');
    if (viewsEl) {
      const vCount = Number(post.viewsCount) || 0;
      viewsEl.textContent = `👁️ ${formatCompactCount(vCount)} ${vCount === 1 ? 'view' : 'views'}`;
    }
  }

  function toggleLikePost(postId) {
    const post = state.posts.find((p) => p.id === postId);
    if (!post) return null;
    post.isLiked = !post.isLiked;
    post.likesCount = Math.max(0, (Number(post.likesCount) || 0) + (post.isLiked ? 1 : -1));
    savePosts(state.posts);
    syncCardEngagementDom(post);
    return post;
  }

  function incrementPostView(postId) {
    const post = state.posts.find((p) => p.id === postId);
    if (!post) return null;
    post.viewsCount = (Number(post.viewsCount) || 0) + 1;
    savePosts(state.posts);
    syncCardEngagementDom(post);
    return post;
  }

  function addCommentToPost(postId, text) {
    const post = state.posts.find((p) => p.id === postId);
    const trimmed = (text || '').trim();
    if (!post || !trimmed) return null;
    if (!Array.isArray(post.comments)) post.comments = [];
    const comment = {
      id: `c-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      author: state.profile.fullName || 'Rento User',
      text: trimmed,
      createdAt: Date.now()
    };
    post.comments.unshift(comment);
    savePosts(state.posts);
    syncCardEngagementDom(post);
    return post;
  }

  // --- City-First Ranking Algorithm (Matches Android RentalViewModel) ---
  function queryRelevanceScore(post, query) {
    const q = query.toLowerCase();
    const city = (post.city || '').toLowerCase();
    const area = (post.area || '').toLowerCase();
    const title = (post.title || '').toLowerCase();
    const country = (post.country || '').toLowerCase();

    let score = 0;
    if (city === q) score += 100;
    else if (city.startsWith(q)) score += 80;
    else if (city.includes(q)) score += 60;

    if (area === q) score += 95;
    else if (area.startsWith(q)) score += 75;
    else if (area.includes(q)) score += 55;

    if (title.includes(q)) score += 20;
    if (country.includes(q)) score += 15;
    return score;
  }

  function deviceLocalityScore(post, locality) {
    let score = 0;
    const userCity = (locality.city || '').trim().toLowerCase();
    const userArea = (locality.area || '').trim().toLowerCase();
    const userCountry = (locality.countryName || '').trim().toLowerCase();

    const pCity = (post.city || '').trim().toLowerCase();
    const pArea = (post.area || '').trim().toLowerCase();
    const pCountry = (post.country || '').trim().toLowerCase();

    if (userCity) {
      if (pCity === userCity) score += 500;
      else if (pCity.includes(userCity) || userCity.includes(pCity)) score += 320;
    }

    if (userArea) {
      if (pArea === userArea) score += 250;
      else if (pArea.includes(userArea) || userArea.includes(pArea)) score += 150;
    }

    if (
      locality.latitude != null &&
      locality.longitude != null &&
      post.latitude != null &&
      post.longitude != null
    ) {
      const distKm = haversineKm(locality.latitude, locality.longitude, post.latitude, post.longitude);
      if (distKm <= 5) score += 220;
      else if (distKm <= 20) score += 160;
      else if (distKm <= 60) score += 100;
      else if (distKm <= 150) score += 40;
    }

    if (userCountry && pCountry === userCountry) {
      score += 120;
    }
    return score;
  }

  function isPostInUserCity(post) {
    const userCity = (state.locality.city || '').trim().toLowerCase();
    if (!userCity) return false;
    const pCity = (post.city || '').trim().toLowerCase();
    return pCity === userCity || pCity.includes(userCity) || userCity.includes(pCity);
  }

  const FEED_BATCH_SIZE = 24;
  let currentRankedPosts = [];
  let renderedPostCount = 0;
  let feedObserver = null;
  let isSubmittingPost = false;

  function rankAndFilterPosts() {
    const f = state.filter;
    const q = f.searchQuery.trim().toLowerCase();
    const filterCountry = f.countryName.trim().toLowerCase();
    const filterCity = f.city.trim().toLowerCase();
    const useLocality = f.sortOrder === 'RELEVANCE_NEWEST';

    // Single O(N) pass for filtering + score precomputation
    const scored = [];
    for (let i = 0; i < state.posts.length; i++) {
      const post = state.posts[i];
      if (f.propertyType && post.propertyType !== f.propertyType) continue;
      if (filterCountry && (post.country || '').toLowerCase() !== filterCountry) continue;
      if (filterCity && (post.city || '').toLowerCase() !== filterCity) continue;

      let qScore = 0;
      if (q) {
        qScore = queryRelevanceScore(post, q);
        if (
          qScore === 0 &&
          !(post.description || '').toLowerCase().includes(q) &&
          !(post.propertyType || '').toLowerCase().includes(q)
        ) {
          continue;
        }
      }
      const lScore = useLocality ? deviceLocalityScore(post, state.locality) : 0;
      scored.push({ post, qScore, lScore });
    }

    scored.sort((a, b) => {
      if (q && a.qScore !== b.qScore) return b.qScore - a.qScore;
      if (f.sortOrder === 'PRICE_LOW_HIGH') return a.post.price - b.post.price;
      if (f.sortOrder === 'PRICE_HIGH_LOW') return b.post.price - a.post.price;
      if (a.lScore !== b.lScore) return b.lScore - a.lScore;
      return (b.post.updatedAt || 0) - (a.post.updatedAt || 0);
    });

    return scored.map((item) => item.post);
  }

  // --- Multi-Layer Auto-Locality Detection (Works GPS ON or OFF) ---
  async function reverseGeocodeOsm(lat, lon) {
    try {
      const ctrl = new AbortController();
      setTimeout(() => ctrl.abort(), 3500);
      const res = await fetch(
        `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${encodeURIComponent(lat)}&lon=${encodeURIComponent(lon)}`,
        { signal: ctrl.signal, headers: { Accept: 'application/json' } }
      );
      if (!res.ok) return null;
      const data = await res.json();
      const addr = data.address || {};
      return {
        countryName: addr.country || '',
        countryIso: (addr.country_code || '').toUpperCase(),
        city: addr.city || addr.town || addr.village || addr.state_district || addr.state || '',
        area: addr.suburb || addr.neighbourhood || addr.road || '',
        latitude: lat,
        longitude: lon,
        sourceLabel: 'Live GPS'
      };
    } catch {
      return null;
    }
  }

  function getBrowserGeo(timeoutMs = 5000) {
    return new Promise((resolve) => {
      if (!navigator.geolocation) return resolve(null);
      navigator.geolocation.getCurrentPosition(
        (pos) => resolve(pos),
        () => resolve(null),
        { enableHighAccuracy: false, timeout: timeoutMs, maximumAge: 300000 }
      );
    });
  }

  async function fetchNetworkLocality() {
    const endpoints = ['https://ipwho.is/', 'https://ipapi.co/json/'];
    for (const url of endpoints) {
      try {
        const ctrl = new AbortController();
        const timer = setTimeout(() => ctrl.abort(), 3000);
        const res = await fetch(url, { signal: ctrl.signal, headers: { Accept: 'application/json' } });
        clearTimeout(timer);
        if (!res.ok) continue;
        const data = await res.json();
        if (data.success === false || data.error) continue;
        const country = (data.country_name || data.country || '').trim();
        const iso = (data.country_code || data.countryCode || '').trim().toUpperCase();
        const city = (data.city || '').trim();
        const area = (data.region || data.district || '').trim();
        if (city || country) {
          return {
            countryName: country,
            countryIso: iso,
            city,
            area,
            latitude: typeof data.latitude === 'number' ? data.latitude : null,
            longitude: typeof data.longitude === 'number' ? data.longitude : null,
            sourceLabel: 'Auto Network'
          };
        }
      } catch {
        // try next endpoint
      }
    }
    return null;
  }

  function detectOfflineDeviceLocality() {
    const tzId = Intl.DateTimeFormat().resolvedOptions().timeZone || '';
    const tzCity = extractCityFromTimeZone(tzId);
    const langRegion = ((navigator.language || '').split('-')[1] || '').toUpperCase();
    const iso = TIMEZONE_TO_ISO[tzId] || langRegion || 'PK';
    const matched = findCountry(iso) || findCountry(state.profile.country) || findCountry('PK');
    return {
      countryName: matched ? matched.name : state.profile.country || 'Pakistan',
      countryIso: matched ? matched.iso2 : iso,
      city: tzCity || state.profile.city || (matched && matched.cities[0]) || 'Lahore',
      area: '',
      latitude: null,
      longitude: null,
      sourceLabel: 'Device Auto'
    };
  }

  async function detectAndApplyDeviceLocality() {
    let detected = null;

    // 1. Silent GPS only if already granted (never triggers unsolicited popup)
    if (navigator.permissions && navigator.permissions.query) {
      try {
        const perm = await navigator.permissions.query({ name: 'geolocation' });
        if (perm.state === 'granted') {
          const pos = await getBrowserGeo(4000);
          if (pos) {
            detected = await reverseGeocodeOsm(pos.coords.latitude, pos.coords.longitude);
          }
        }
      } catch {
        // ignore permissions API quirks
      }
    }

    // 2. Zero-permission Network IP geolocation
    if (!detected) {
      detected = await fetchNetworkLocality();
    }

    // 3. Offline browser timezone + region + saved profile
    if (!detected) {
      detected = detectOfflineDeviceLocality();
    }

    applyLocalityResult(detected);
  }

  function applyLocalityResult(detected) {
    const matched = findCountry(detected.countryIso) || findCountry(detected.countryName) || findCountry('PK');
    const resolvedCity =
      detected.city || state.profile.city || (matched && matched.cities[0]) || '';

    state.locality = {
      countryName: (matched && matched.name) || detected.countryName,
      countryIso: (matched && matched.iso2) || detected.countryIso,
      countryFlag: (matched && matched.flag) || '🌍',
      city: resolvedCity,
      area: detected.area || '',
      latitude: detected.latitude ?? null,
      longitude: detected.longitude ?? null,
      sourceLabel: detected.sourceLabel || 'Device Auto',
      isReady: true
    };

    if (matched && !state.form.editingPostId && !document.getElementById('postTitle').value.trim()) {
      setFormCountry(matched, resolvedCity);
    }

    renderLocalityBanner();
    renderHomeFeed();
  }

  async function handleNearMeGps() {
    showToast('Detecting live GPS location…');
    const pos = await getBrowserGeo(6500);
    if (pos) {
      const geo = await reverseGeocodeOsm(pos.coords.latitude, pos.coords.longitude);
      if (geo) {
        applyLocalityResult(geo);
        if (geo.city) {
          state.filter.city = geo.city;
          state.filter.countryName = state.locality.countryName;
        }
        renderFiltersUi();
        renderHomeFeed();
        showToast(`Showing properties in ${geo.city || state.locality.countryName}`);
        return;
      }
    }
    await detectAndApplyDeviceLocality();
    showToast(`GPS unavailable — showing ${state.locality.city || 'your region'} via ${state.locality.sourceLabel}`);
  }

  // --- Rendering ---
  function renderLocalityBanner() {
    const flagEl = document.getElementById('localityFlag');
    const titleEl = document.getElementById('localityTitle');
    const srcEl = document.getElementById('localitySource');
    const loc = state.locality;

    flagEl.textContent = loc.countryFlag || '🌍';
    if (!loc.isReady) {
      titleEl.textContent = 'Detecting your city automatically…';
      srcEl.textContent = 'Smart local-city priority active (GPS on or off)';
      return;
    }
    const cityLabel = [loc.city, loc.countryName].filter(Boolean).join(', ');
    titleEl.textContent = `${cityLabel || 'Worldwide'} • Top Priority`;
    srcEl.textContent = `${loc.sourceLabel} — Properties in your city rank first`;
  }

  function renderFiltersUi() {
    document.querySelectorAll('#typeChips .chip').forEach((btn) => {
      btn.classList.toggle('active', (btn.dataset.type || '') === state.filter.propertyType);
    });

    const btnCountry = document.getElementById('btnFilterCountry');
    const cObj = findCountry(state.filter.countryName);
    btnCountry.textContent = cObj
      ? `${cObj.flag} ${cObj.name}`
      : `🌍 Country (${Math.max(state.countries.length, 300)}+)`;
    btnCountry.classList.toggle('active', Boolean(state.filter.countryName));

    const btnCity = document.getElementById('btnFilterCity');
    btnCity.textContent = state.filter.city ? `🏙️ ${state.filter.city}` : '🏙️ All Cities';
    btnCity.classList.toggle('active', Boolean(state.filter.city));

    const sortMap = {
      RELEVANCE_NEWEST: '⇅ Nearby & Relevant',
      PRICE_LOW_HIGH: '⇅ Price: Low to High',
      PRICE_HIGH_LOW: '⇅ Price: High to Low'
    };
    document.getElementById('btnSortOrder').textContent = sortMap[state.filter.sortOrder];

    const hasFilters = Boolean(
      state.filter.searchQuery.trim() ||
        state.filter.propertyType ||
        state.filter.countryName ||
        state.filter.city ||
        state.filter.sortOrder !== 'RELEVANCE_NEWEST'
    );
    document.getElementById('btnClearAllFilters').classList.toggle('hidden', !hasFilters);
    document.getElementById('btnClearSearch').classList.toggle('hidden', !state.filter.searchQuery);
  }

  function buildPostCardHtml(post) {
    const imgs = post.images && post.images.length ? post.images : [defaultImageForType(post.propertyType)];
    const inYourCity = isPostInUserCity(post);
    const typeLabel = TYPE_LABELS[post.propertyType] || 'Property';
    const typeIcon = TYPE_ICONS[post.propertyType] || '🏠';
    const cleanWa = (post.whatsappNumber || post.phoneNumber || '').replace(/[^\d]/g, '');
    const cleanTel = (post.phoneNumber || '').replace(/\s+/g, '');
    const waText = encodeURIComponent(
      `Assalam-o-Alaikum, I saw your "${post.title}" (${post.area}, ${post.city}) on Rento.`
    );
    const likesCount = Number(post.likesCount) || 0;
    const commentsCount = Array.isArray(post.comments) ? post.comments.length : 0;
    const viewsCount = Number(post.viewsCount) || 0;

    return `
      <article class="post-card type-${escapeHtml(post.propertyType)}" data-post-id="${escapeHtml(post.id)}">
        <div class="card-media">
          <img src="${escapeHtml(imgs[0])}" alt="${escapeHtml(post.title)}" loading="lazy" decoding="async" />
          <div class="card-media-scrim"></div>
          <div class="card-badges-tl">
            <span class="type-badge">${typeIcon} ${escapeHtml(typeLabel)}</span>
            ${inYourCity ? '<span class="local-city-badge">In Your City</span>' : ''}
          </div>
          ${imgs.length > 1 ? `<span class="photo-count-badge">📷 ${imgs.length}</span>` : ''}
          <span class="price-badge">${escapeHtml(formatPrice(post.price, post.currencyCode, post.currencySymbol))} / mo</span>
        </div>
        <div class="card-body">
          <div class="card-location-row">
            <div>
              <div class="card-city">${escapeHtml(post.city)}</div>
              <div class="card-area">${escapeHtml(post.area)}</div>
              <div class="card-country">${escapeHtml(post.countryFlag || '🌍')} ${escapeHtml(post.country)}</div>
            </div>
            <button type="button" class="card-search-btn" data-quick-city="${escapeHtml(post.city)}" title="Search in ${escapeHtml(post.city)}">🔍</button>
          </div>
          <h3 class="card-title">${escapeHtml(post.title)}</h3>
          <p class="card-desc">${escapeHtml(post.description)}</p>
          <div class="card-actions">
            <a class="btn-call" href="tel:${escapeHtml(cleanTel)}" onclick="event.stopPropagation()">📞 Call</a>
            <a class="btn-whatsapp" href="https://wa.me/${escapeHtml(cleanWa)}?text=${waText}" target="_blank" rel="noopener" onclick="event.stopPropagation()">💬 WhatsApp</a>
          </div>
          <div class="card-engagement">
            <div class="engage-actions">
              <button type="button" class="engage-btn ${post.isLiked ? 'liked' : ''}" data-like-id="${escapeHtml(post.id)}" aria-label="Like property">
                ${post.isLiked ? '❤️' : '🤍'} <span>${formatCompactCount(likesCount)}</span>
              </button>
              <button type="button" class="engage-btn" data-comment-id="${escapeHtml(post.id)}" aria-label="Comment on property">
                💬 <span>${formatCompactCount(commentsCount)}</span>
              </button>
            </div>
            <span class="engage-views" data-views-id="${escapeHtml(post.id)}">
              👁️ ${formatCompactCount(viewsCount)} ${viewsCount === 1 ? 'view' : 'views'}
            </span>
          </div>
        </div>
      </article>
    `;
  }

  function appendNextFeedBatch() {
    if (renderedPostCount >= currentRankedPosts.length) {
      document.getElementById('feedSentinel')?.classList.add('hidden');
      return;
    }
    const grid = document.getElementById('postsGrid');
    const slice = currentRankedPosts.slice(renderedPostCount, renderedPostCount + FEED_BATCH_SIZE);
    grid.insertAdjacentHTML('beforeend', slice.map(buildPostCardHtml).join(''));
    renderedPostCount += slice.length;

    const sentinel = document.getElementById('feedSentinel');
    if (sentinel) {
      sentinel.classList.toggle('hidden', renderedPostCount >= currentRankedPosts.length);
    }
  }

  function renderHomeFeed() {
    currentRankedPosts = rankAndFilterPosts();
    renderedPostCount = 0;
    const grid = document.getElementById('postsGrid');
    const empty = document.getElementById('emptyState');
    const sentinel = document.getElementById('feedSentinel');
    const countText = document.getElementById('resultsCountText');

    countText.textContent = `${currentRankedPosts.length} ${currentRankedPosts.length === 1 ? 'property' : 'properties'} found`;

    if (currentRankedPosts.length === 0) {
      grid.innerHTML = '';
      sentinel?.classList.add('hidden');
      empty.classList.remove('hidden');
      return;
    }

    empty.classList.add('hidden');
    grid.innerHTML = '';
    appendNextFeedBatch();
  }

  function renderProfileView() {
    document.getElementById('profileAvatarImg').src = state.profile.avatarUrl || '/assets/ic_rental_logo.jpg';
    document.getElementById('profileDisplayName').textContent = state.profile.fullName || 'Rento User';
    document.getElementById('profileDisplayLocation').textContent =
      [state.profile.city, state.profile.country].filter(Boolean).join(', ') || 'Worldwide';

    document.getElementById('profileName').value = state.profile.fullName || '';
    document.getElementById('profilePhone').value = state.profile.phone || '';
    document.getElementById('profileWhatsapp').value = state.profile.whatsapp || '';
    document.getElementById('profileCity').value = state.profile.city || '';
    const cObj = findCountry(state.profile.country);
    document.getElementById('btnProfileCountry').textContent = cObj
      ? `${cObj.flag} ${cObj.name}`
      : state.profile.country || '🇵🇰 Pakistan';

    const myPosts = state.posts.filter((p) => p.isMine);
    document.getElementById('myPostsCount').textContent = String(myPosts.length);
    const listEl = document.getElementById('myPostsList');
    const emptyEl = document.getElementById('myPostsEmpty');

    if (myPosts.length === 0) {
      listEl.innerHTML = '';
      emptyEl.classList.remove('hidden');
      return;
    }

    emptyEl.classList.add('hidden');
    listEl.innerHTML = myPosts
      .map((p) => {
        const thumb = (p.images && p.images[0]) || defaultImageForType(p.propertyType);
        return `
          <div class="my-post-row">
            <img src="${escapeHtml(thumb)}" alt="${escapeHtml(p.title)}" />
            <div class="my-post-info">
              <strong>${escapeHtml(p.city)} — ${escapeHtml(p.area)}</strong>
              <div>${escapeHtml(p.title)}</div>
              <small>${escapeHtml(formatPrice(p.price, p.currencyCode, p.currencySymbol))} / mo</small>
            </div>
            <div class="my-post-actions">
              <button type="button" class="btn-edit-sm" data-edit-id="${escapeHtml(p.id)}">Edit</button>
              <button type="button" class="btn-del-sm" data-del-id="${escapeHtml(p.id)}">Delete</button>
            </div>
          </div>
        `;
      })
      .join('');
  }

  // --- Navigation ---
  function switchView(viewName) {
    document.querySelectorAll('.view').forEach((v) => {
      v.classList.toggle('active', v.id === `view-${viewName}`);
    });
    document.querySelectorAll('[data-nav]').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.nav === viewName);
    });
    if (viewName === 'profile') renderProfileView();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  // --- Modals ---
  function openModal(title, html) {
    document.getElementById('modalTitle').textContent = title;
    const body = document.getElementById('modalBody');
    body.innerHTML = html;
    document.getElementById('modalBackdrop').classList.remove('hidden');
    return body;
  }

  function closeModal() {
    document.getElementById('modalBackdrop').classList.add('hidden');
  }

  function openCountryPicker({ includeAllOption, onSelect }) {
    const body = openModal(
      'Select Country',
      `<input type="search" id="countryModalSearch" class="picker-search" placeholder="Search 500+ countries…" />
       <div id="countryModalList" class="picker-list"></div>`
    );
    const listEl = body.querySelector('#countryModalList');
    const searchEl = body.querySelector('#countryModalSearch');

    function draw(q) {
      const term = (q || '').trim().toLowerCase();
      const matches = state.countries.filter(
        (c) => !term || c.name.toLowerCase().includes(term) || c.iso2.toLowerCase().includes(term)
      );
      let html = '';
      if (includeAllOption && !term) {
        html += `<button type="button" class="picker-option" data-iso="__ALL__"><span>🌍 All Countries</span><span>Show All</span></button>`;
      }
      html += matches
        .slice(0, 120)
        .map(
          (c) =>
            `<button type="button" class="picker-option" data-iso="${escapeHtml(c.iso2)}">
              <span>${escapeHtml(c.flag)} ${escapeHtml(c.name)}</span>
              <span>${escapeHtml(c.currencyCode)} • ${escapeHtml(c.dialCode)}</span>
            </button>`
        )
        .join('');
      listEl.innerHTML = html || '<p class="muted-hint">No matching country found.</p>';
    }

    draw('');
    searchEl.addEventListener('input', (e) => draw(e.target.value));
    listEl.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-iso]');
      if (!btn) return;
      const iso = btn.dataset.iso;
      closeModal();
      if (iso === '__ALL__') onSelect(null);
      else onSelect(findCountry(iso));
    });
    setTimeout(() => searchEl.focus(), 50);
  }

  function openCityPicker({ countryObj, includeAllOption, onSelect }) {
    const cities = countryObj
      ? countryObj.cities
      : Array.from(new Set(state.posts.map((p) => p.city))).sort();
    const body = openModal(
      `Select City${countryObj ? ` (${countryObj.name})` : ''}`,
      `<input type="search" id="cityModalSearch" class="picker-search" placeholder="Search city…" />
       <div id="cityModalList" class="picker-list"></div>`
    );
    const listEl = body.querySelector('#cityModalList');
    const searchEl = body.querySelector('#cityModalSearch');

    function draw(q) {
      const term = (q || '').trim().toLowerCase();
      const filtered = cities.filter((c) => !term || c.toLowerCase().includes(term));
      let html = '';
      if (includeAllOption && !term) {
        html += `<button type="button" class="picker-option" data-city="__ALL__"><span>🏙️ All Cities</span><span>Reset</span></button>`;
      }
      html += filtered
        .slice(0, 150)
        .map(
          (c) =>
            `<button type="button" class="picker-option" data-city="${escapeHtml(c)}"><span>${escapeHtml(c)}</span><span>Select</span></button>`
        )
        .join('');
      listEl.innerHTML = html || '<p class="muted-hint">No city matched. You can also type custom city in the form.</p>';
    }

    draw('');
    searchEl.addEventListener('input', (e) => draw(e.target.value));
    listEl.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-city]');
      if (!btn) return;
      const val = btn.dataset.city;
      closeModal();
      onSelect(val === '__ALL__' ? '' : val);
    });
    setTimeout(() => searchEl.focus(), 50);
  }

  function openSortModal() {
    const options = [
      { id: 'RELEVANCE_NEWEST', label: 'Nearby & Relevant (Your City First)' },
      { id: 'PRICE_LOW_HIGH', label: 'Price: Low to High' },
      { id: 'PRICE_HIGH_LOW', label: 'Price: High to Low' }
    ];
    const body = openModal(
      'Sort Properties',
      `<div class="picker-list">
        ${options
          .map(
            (o) =>
              `<button type="button" class="picker-option" data-sort="${o.id}">
                <span>${o.label}</span>
                <span>${state.filter.sortOrder === o.id ? '✓' : ''}</span>
              </button>`
          )
          .join('')}
      </div>`
    );
    body.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-sort]');
      if (!btn) return;
      state.filter.sortOrder = btn.dataset.sort;
      closeModal();
      renderFiltersUi();
      renderHomeFeed();
    });
  }

  function renderCommentsListHtml(comments) {
    if (!comments || comments.length === 0) {
      return '<p class="muted-hint" style="margin:4px 0;">No comments yet. Be the first to ask or comment!</p>';
    }
    return comments
      .map(
        (c) => `
          <div class="comment-item">
            <div class="comment-meta">
              <strong>${escapeHtml(c.author || 'Rento User')}</strong>
              <span>${escapeHtml(formatCommentTime(c.createdAt))}</span>
            </div>
            <p class="comment-text">${escapeHtml(c.text)}</p>
          </div>
        `
      )
      .join('');
  }

  function openPostDetailModal(post, focusComments = false) {
    const activePost = incrementPostView(post.id) || post;
    const imgs = activePost.images && activePost.images.length ? activePost.images : [defaultImageForType(activePost.propertyType)];
    const cleanWa = (activePost.whatsappNumber || activePost.phoneNumber || '').replace(/[^\d]/g, '');
    const cleanTel = (activePost.phoneNumber || '').replace(/\s+/g, '');
    const waText = encodeURIComponent(
      `Assalam-o-Alaikum, I am interested in "${activePost.title}" (${activePost.area}, ${activePost.city}) listed on Rento.`
    );
    const comments = Array.isArray(activePost.comments) ? activePost.comments : [];
    const viewsCount = Number(activePost.viewsCount) || 0;
    const likesCount = Number(activePost.likesCount) || 0;

    const body = openModal(
      TYPE_LABELS[activePost.propertyType] || 'Property Details',
      `
        <div class="detail-gallery">
          ${imgs.map((src) => `<img src="${escapeHtml(src)}" alt="${escapeHtml(activePost.title)}" />`).join('')}
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:8px;">
          <span class="type-badge" style="background:var(--emerald-primary);">${TYPE_ICONS[activePost.propertyType] || '🏠'} ${escapeHtml(TYPE_LABELS[activePost.propertyType])}</span>
          ${isPostInUserCity(activePost) ? '<span class="local-city-badge">In Your City</span>' : ''}
        </div>
        <div class="card-city">${escapeHtml(activePost.city)}</div>
        <div class="card-area">${escapeHtml(activePost.area)}</div>
        <div class="card-country" style="margin-bottom:10px;">${escapeHtml(activePost.countryFlag || '🌍')} ${escapeHtml(activePost.country)}</div>
        <div style="font-size:20px;font-weight:800;color:var(--emerald-primary);margin-bottom:10px;">
          ${escapeHtml(formatPrice(activePost.price, activePost.currencyCode, activePost.currencySymbol))} / month
        </div>
        <h3 style="margin:0 0 6px;">${escapeHtml(activePost.title)}</h3>
        <p style="margin:0 0 12px;color:var(--text-muted);line-height:1.5;">${escapeHtml(activePost.description)}</p>
        <p style="margin:0 0 10px;font-size:13px;color:var(--text-muted);">Posted by <strong>${escapeHtml(activePost.ownerName || 'Owner')}</strong></p>
        <div class="card-actions">
          <a class="btn-call" href="tel:${escapeHtml(cleanTel)}">📞 Call Owner</a>
          <a class="btn-whatsapp" href="https://wa.me/${escapeHtml(cleanWa)}?text=${waText}" target="_blank" rel="noopener">💬 WhatsApp Owner</a>
        </div>
        <div class="detail-stats-bar">
          <div class="engage-actions">
            <button type="button" id="btnDetailLike" class="engage-btn ${activePost.isLiked ? 'liked' : ''}">
              ${activePost.isLiked ? '❤️' : '🤍'} <span id="detailLikesCount">${formatCompactCount(likesCount)}</span> Likes
            </button>
            <span class="engage-btn" style="cursor:default;">
              💬 <span id="detailCommentsCount">${formatCompactCount(comments.length)}</span> Comments
            </span>
          </div>
          <span class="engage-views">👁️ ${formatCompactCount(viewsCount)} ${viewsCount === 1 ? 'view' : 'views'}</span>
        </div>
        <div class="comments-section" id="detailCommentsSection">
          <h4>Comments (<span id="detailCommentsHeaderCount">${comments.length}</span>)</h4>
          <form id="detailCommentForm" class="comment-form">
            <input type="text" id="detailCommentInput" class="comment-input" placeholder="Write a comment or question…" maxlength="400" required />
            <button type="submit" class="comment-send-btn">Post</button>
          </form>
          <div id="detailCommentsList" class="comments-list">
            ${renderCommentsListHtml(comments)}
          </div>
        </div>
      `
    );

    const likeBtn = body.querySelector('#btnDetailLike');
    likeBtn?.addEventListener('click', () => {
      const updated = toggleLikePost(activePost.id);
      if (!updated) return;
      likeBtn.classList.toggle('liked', Boolean(updated.isLiked));
      likeBtn.innerHTML = `${updated.isLiked ? '❤️' : '🤍'} <span id="detailLikesCount">${formatCompactCount(updated.likesCount)}</span> Likes`;
    });

    const commentForm = body.querySelector('#detailCommentForm');
    const commentInput = body.querySelector('#detailCommentInput');
    const commentsList = body.querySelector('#detailCommentsList');
    commentForm?.addEventListener('submit', (e) => {
      e.preventDefault();
      const updated = addCommentToPost(activePost.id, commentInput.value);
      if (!updated) return;
      commentInput.value = '';
      commentsList.innerHTML = renderCommentsListHtml(updated.comments);
      body.querySelector('#detailCommentsCount').textContent = formatCompactCount(updated.comments.length);
      body.querySelector('#detailCommentsHeaderCount').textContent = String(updated.comments.length);
      showToast('Comment posted!');
    });

    if (focusComments && commentInput) {
      setTimeout(() => {
        body.querySelector('#detailCommentsSection')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
        commentInput.focus();
      }, 90);
    }
  }

  // --- Post Form Helpers ---
  function setFormCountry(country, preferredCity) {
    state.form.countryName = country.name;
    state.form.countryIso2 = country.iso2;
    state.form.countryFlag = country.flag;
    state.form.dialCode = country.dialCode;
    state.form.currencyCode = country.currencyCode;
    state.form.currencySymbol = country.currencySymbol;

    document.getElementById('btnFormCountry').textContent =
      `${country.flag} ${country.name} (${country.currencyCode})`;
    document.getElementById('formCurrencyLabel').textContent =
      `${country.currencyCode} ${country.currencySymbol}`;

    const cityInput = document.getElementById('postCity');
    if (preferredCity) cityInput.value = preferredCity;
    else if (!cityInput.value.trim()) cityInput.value = (country.cities && country.cities[0]) || '';

    const phoneInput = document.getElementById('postPhone');
    if (!phoneInput.value.trim() || phoneInput.value.trim().length <= 5) {
      phoneInput.value = country.dialCode;
    }
  }

  function renderFormImagePreviews() {
    const strip = document.getElementById('formImagePreviews');
    strip.innerHTML = state.form.imageDataUrls
      .map(
        (src, idx) => `
        <div class="preview-item">
          <img src="${src}" alt="Selected property photo ${idx + 1}" />
          <button type="button" class="preview-remove" data-remove-img="${idx}" aria-label="Remove photo">✕</button>
        </div>`
      )
      .join('');
  }

  function resetPostForm() {
    state.form.editingPostId = null;
    state.form.propertyType = 'MKAN';
    state.form.imageDataUrls = [];
    state.form.latitude = state.locality.latitude;
    state.form.longitude = state.locality.longitude;

    document.getElementById('formHeading').textContent = 'Post Property Free';
    document.getElementById('btnSubmitPost').textContent = 'Publish Property Free on Rento';
    document.getElementById('btnCancelEdit').classList.add('hidden');
    document.getElementById('propertyForm').reset();
    document.getElementById('chkSameWhatsapp').checked = true;
    document.getElementById('postWhatsapp').disabled = true;
    document.getElementById('formError').classList.add('hidden');

    document.querySelectorAll('[data-form-type]').forEach((b) => {
      b.classList.toggle('active', b.dataset.formType === 'MKAN');
    });

    const country = findCountry(state.locality.countryName || state.profile.country) || findCountry('PK');
    if (country) setFormCountry(country, state.locality.city || state.profile.city);
    if (state.profile.phone) document.getElementById('postPhone').value = state.profile.phone;
    renderFormImagePreviews();
  }

  function startEditingPost(post) {
    state.form.editingPostId = post.id;
    state.form.propertyType = post.propertyType;
    state.form.imageDataUrls = [...(post.images || [])];
    state.form.latitude = post.latitude ?? null;
    state.form.longitude = post.longitude ?? null;

    document.getElementById('formHeading').textContent = 'Edit Your Property';
    document.getElementById('btnSubmitPost').textContent = 'Save Property Changes';
    document.getElementById('btnCancelEdit').classList.remove('hidden');

    const cObj = findCountry(post.country) || findCountry('PK');
    if (cObj) setFormCountry(cObj, post.city);

    document.getElementById('postTitle').value = post.title;
    document.getElementById('postCity').value = post.city;
    document.getElementById('postArea').value = post.area;
    document.getElementById('postPrice').value = String(post.price);
    document.getElementById('postDescription').value = post.description;
    document.getElementById('postPhone').value = post.phoneNumber;
    const sameWa = !post.whatsappNumber || post.whatsappNumber === post.phoneNumber;
    document.getElementById('chkSameWhatsapp').checked = sameWa;
    document.getElementById('postWhatsapp').disabled = sameWa;
    document.getElementById('postWhatsapp').value = post.whatsappNumber || '';

    document.querySelectorAll('[data-form-type]').forEach((b) => {
      b.classList.toggle('active', b.dataset.formType === post.propertyType);
    });
    renderFormImagePreviews();
    switchView('post');
  }

  function resizeImageFile(file, maxDim = 820) {
    return new Promise((resolve) => {
      const reader = new FileReader();
      reader.onload = () => {
        const img = new Image();
        img.onload = () => {
          const scale = Math.min(1, maxDim / Math.max(img.width, img.height));
          const canvas = document.createElement('canvas');
          canvas.width = Math.round(img.width * scale);
          canvas.height = Math.round(img.height * scale);
          canvas.getContext('2d').drawImage(img, 0, 0, canvas.width, canvas.height);
          resolve(canvas.toDataURL('image/jpeg', 0.78));
        };
        img.onerror = () => resolve(null);
        img.src = reader.result;
      };
      reader.onerror = () => resolve(null);
      reader.readAsDataURL(file);
    });
  }

  // --- Wire Events ---
  function bindEvents() {
    document.querySelectorAll('[data-nav]').forEach((btn) => {
      btn.addEventListener('click', () => switchView(btn.dataset.nav));
    });

    document.getElementById('btnHeroPostFree').addEventListener('click', () => {
      resetPostForm();
      switchView('post');
    });

    document.getElementById('btnNearMeGps').addEventListener('click', handleNearMeGps);

    const localityBanner = document.getElementById('autoLocalityBanner');
    localityBanner.addEventListener('click', async () => {
      showToast('Refreshing local city priority…');
      await detectAndApplyDeviceLocality();
      showToast(`Top priority set to ${state.locality.city || state.locality.countryName}`);
    });

    const searchInput = document.getElementById('homeSearchInput');
    let searchRaf = 0;
    searchInput.addEventListener('input', (e) => {
      state.filter.searchQuery = e.target.value;
      cancelAnimationFrame(searchRaf);
      searchRaf = requestAnimationFrame(() => {
        renderFiltersUi();
        renderHomeFeed();
      });
    });

    document.getElementById('btnClearSearch').addEventListener('click', () => {
      searchInput.value = '';
      state.filter.searchQuery = '';
      renderFiltersUi();
      renderHomeFeed();
    });

    document.getElementById('typeChips').addEventListener('click', (e) => {
      const btn = e.target.closest('[data-type]');
      if (!btn) return;
      const val = btn.dataset.type || '';
      state.filter.propertyType = state.filter.propertyType === val ? '' : val;
      renderFiltersUi();
      renderHomeFeed();
    });

    document.getElementById('btnFilterCountry').addEventListener('click', () => {
      openCountryPicker({
        includeAllOption: true,
        onSelect: (country) => {
          state.filter.countryName = country ? country.name : '';
          state.filter.city = '';
          renderFiltersUi();
          renderHomeFeed();
        }
      });
    });

    document.getElementById('btnFilterCity').addEventListener('click', () => {
      openCityPicker({
        countryObj: findCountry(state.filter.countryName),
        includeAllOption: true,
        onSelect: (city) => {
          state.filter.city = city;
          renderFiltersUi();
          renderHomeFeed();
        }
      });
    });

    document.getElementById('btnSortOrder').addEventListener('click', openSortModal);

    const resetAllFilters = () => {
      searchInput.value = '';
      state.filter = {
        searchQuery: '',
        propertyType: '',
        countryName: '',
        city: '',
        sortOrder: 'RELEVANCE_NEWEST'
      };
      renderFiltersUi();
      renderHomeFeed();
    };
    document.getElementById('btnClearAllFilters').addEventListener('click', resetAllFilters);
    document.getElementById('btnEmptyReset').addEventListener('click', resetAllFilters);

    document.getElementById('postsGrid').addEventListener('click', (e) => {
      const likeBtn = e.target.closest('[data-like-id]');
      if (likeBtn) {
        e.stopPropagation();
        toggleLikePost(likeBtn.dataset.likeId);
        return;
      }

      const commentBtn = e.target.closest('[data-comment-id]');
      if (commentBtn) {
        e.stopPropagation();
        const post = state.posts.find((p) => p.id === commentBtn.dataset.commentId);
        if (post) openPostDetailModal(post, true);
        return;
      }

      const searchBtn = e.target.closest('[data-quick-city]');
      if (searchBtn) {
        e.stopPropagation();
        const city = searchBtn.dataset.quickCity;
        searchInput.value = city;
        state.filter.searchQuery = city;
        state.filter.countryName = '';
        state.filter.city = '';
        renderFiltersUi();
        renderHomeFeed();
        window.scrollTo({ top: 0, behavior: 'smooth' });
        return;
      }

      const card = e.target.closest('[data-post-id]');
      if (card) {
        const post = state.posts.find((p) => p.id === card.dataset.postId);
        if (post) openPostDetailModal(post, false);
      }
    });

    // Post Form Events
    document.getElementById('formTypeSelector').addEventListener('click', (e) => {
      const btn = e.target.closest('[data-form-type]');
      if (!btn) return;
      state.form.propertyType = btn.dataset.formType;
      document.querySelectorAll('[data-form-type]').forEach((b) => {
        b.classList.toggle('active', b === btn);
      });
    });

    document.getElementById('btnFormCountry').addEventListener('click', () => {
      openCountryPicker({
        includeAllOption: false,
        onSelect: (country) => {
          if (country) setFormCountry(country, '');
        }
      });
    });

    document.getElementById('btnFormCityList').addEventListener('click', () => {
      openCityPicker({
        countryObj: findCountry(state.form.countryName),
        includeAllOption: false,
        onSelect: (city) => {
          if (city) document.getElementById('postCity').value = city;
        }
      });
    });

    document.getElementById('btnFormGps').addEventListener('click', async () => {
      const status = document.getElementById('formGpsStatus');
      status.textContent = 'Detecting…';
      const pos = await getBrowserGeo(6500);
      if (pos) {
        const geo = await reverseGeocodeOsm(pos.coords.latitude, pos.coords.longitude);
        if (geo) {
          const matched = findCountry(geo.countryIso) || findCountry(geo.countryName);
          if (matched) setFormCountry(matched, geo.city);
          if (geo.city) document.getElementById('postCity').value = geo.city;
          if (geo.area) document.getElementById('postArea').value = geo.area;
          state.form.latitude = geo.latitude;
          state.form.longitude = geo.longitude;
          status.textContent = `Detected: ${geo.city || geo.countryName}`;
          return;
        }
      }
      status.textContent = 'GPS unavailable — enter city & area manually.';
    });

    const chkSameWa = document.getElementById('chkSameWhatsapp');
    const postWa = document.getElementById('postWhatsapp');
    postWa.disabled = true;
    chkSameWa.addEventListener('change', () => {
      postWa.disabled = chkSameWa.checked;
    });

    document.getElementById('postImagesInput').addEventListener('change', async (e) => {
      const files = Array.from(e.target.files || []);
      for (const file of files) {
        if (state.form.imageDataUrls.length >= 6) break;
        const resized = await resizeImageFile(file, 800);
        if (resized) state.form.imageDataUrls.push(resized);
      }
      renderFormImagePreviews();
      e.target.value = '';
    });

    document.getElementById('formImagePreviews').addEventListener('click', (e) => {
      const btn = e.target.closest('[data-remove-img]');
      if (!btn) return;
      const idx = Number(btn.dataset.removeImg);
      state.form.imageDataUrls.splice(idx, 1);
      renderFormImagePreviews();
    });

    document.getElementById('btnCancelEdit').addEventListener('click', () => {
      resetPostForm();
      switchView('profile');
    });

    document.getElementById('propertyForm').addEventListener('submit', (e) => {
      e.preventDefault();
      if (isSubmittingPost) return;
      const errEl = document.getElementById('formError');
      const title = document.getElementById('postTitle').value.trim();
      const city = document.getElementById('postCity').value.trim();
      const area = document.getElementById('postArea').value.trim();
      const price = Number(document.getElementById('postPrice').value);
      const description = document.getElementById('postDescription').value.trim();
      const phone = document.getElementById('postPhone').value.trim();
      const whatsapp = chkSameWa.checked ? phone : postWa.value.trim();

      let err = '';
      if (title.length < 3) err = 'Please enter a property title (at least 3 characters).';
      else if (!city) err = 'Please enter or select a city.';
      else if (!area) err = 'Please enter the area / sector / street.';
      else if (!price || price <= 0) err = 'Please enter a valid monthly rental price.';
      else if (phone.length < 6) err = 'Please enter a valid contact phone number.';

      if (err) {
        errEl.textContent = err;
        errEl.classList.remove('hidden');
        return;
      }
      errEl.classList.add('hidden');

      const imgs = state.form.imageDataUrls.length
        ? [...state.form.imageDataUrls]
        : [defaultImageForType(state.form.propertyType)];

      const existingIdx = state.form.editingPostId
        ? state.posts.findIndex((p) => p.id === state.form.editingPostId)
        : -1;

      const existing = existingIdx >= 0 ? state.posts[existingIdx] : null;
      const record = {
        id: existing ? existing.id : `post-${Date.now()}`,
        title,
        propertyType: state.form.propertyType,
        country: state.form.countryName,
        countryFlag: state.form.countryFlag,
        city,
        area,
        currencyCode: state.form.currencyCode,
        currencySymbol: state.form.currencySymbol,
        price,
        description: description || `Available for rent in ${area}, ${city}.`,
        phoneNumber: phone,
        whatsappNumber: whatsapp || phone,
        images: imgs,
        ownerName: state.profile.fullName || 'Rento User',
        latitude: state.form.latitude,
        longitude: state.form.longitude,
        isMine: true,
        viewsCount: existing ? Number(existing.viewsCount) || 0 : 0,
        likesCount: existing ? Number(existing.likesCount) || 0 : 0,
        isLiked: existing ? Boolean(existing.isLiked) : false,
        comments: existing && Array.isArray(existing.comments) ? existing.comments : [],
        updatedAt: Date.now()
      };

      const updated = [...state.posts];
      if (existingIdx >= 0) {
        updated[existingIdx] = record;
        showToast('Property post updated!');
      } else {
        updated.unshift(record);
        showToast('Property post published live on Home!');
      }

      isSubmittingPost = true;
      try {
        savePosts(updated);
        resetPostForm();
        renderHomeFeed();
        switchView('home');
      } finally {
        isSubmittingPost = false;
      }
    });

    // Profile Events
    document.getElementById('profileAvatarInput').addEventListener('change', async (e) => {
      const file = e.target.files && e.target.files[0];
      if (!file) return;
      const resized = await resizeImageFile(file, 360);
      if (resized) {
        saveProfile({ ...state.profile, avatarUrl: resized });
        renderProfileView();
        showToast('Profile photo updated!');
      }
    });

    document.getElementById('btnProfileCountry').addEventListener('click', () => {
      openCountryPicker({
        includeAllOption: false,
        onSelect: (country) => {
          if (!country) return;
          saveProfile({ ...state.profile, country: country.name });
          renderProfileView();
        }
      });
    });

    document.getElementById('profileForm').addEventListener('submit', (e) => {
      e.preventDefault();
      saveProfile({
        ...state.profile,
        fullName: document.getElementById('profileName').value.trim() || 'Rento User',
        phone: document.getElementById('profilePhone').value.trim(),
        whatsapp: document.getElementById('profileWhatsapp').value.trim(),
        city: document.getElementById('profileCity').value.trim()
      });
      renderProfileView();
      showToast('Profile saved!');
    });

    function openDeleteConfirmModal(post) {
      const body = openModal(
        'Delete Rental Post?',
        `
          <p style="margin:0 0 18px;color:var(--text-muted);line-height:1.5;">
            Do you want to delete <strong>"${escapeHtml(post.title)}"</strong> (${escapeHtml(post.city)}, ${escapeHtml(post.area)})?
          </p>
          <div class="card-actions">
            <button type="button" id="btnDeleteNo" class="btn-outline" style="min-height:46px;font-weight:800;">No</button>
            <button type="button" id="btnDeleteYes" class="btn-del-sm" style="min-height:46px;font-size:14.5px;font-weight:800;background:var(--danger-red);color:#fff;">Yes</button>
          </div>
        `
      );
      body.querySelector('#btnDeleteNo').addEventListener('click', closeModal);
      body.querySelector('#btnDeleteYes').addEventListener('click', () => {
        const next = state.posts.filter((p) => p.id !== post.id);
        savePosts(next);
        closeModal();
        renderProfileView();
        renderHomeFeed();
        showToast('Post deleted.');
      });
    }

    document.getElementById('myPostsList').addEventListener('click', (e) => {
      const editBtn = e.target.closest('[data-edit-id]');
      if (editBtn) {
        const post = state.posts.find((p) => p.id === editBtn.dataset.editId);
        if (post) startEditingPost(post);
        return;
      }
      const delBtn = e.target.closest('[data-del-id]');
      if (delBtn) {
        const post = state.posts.find((p) => p.id === delBtn.dataset.delId);
        if (post) openDeleteConfirmModal(post);
      }
    });

    // Modal close
    document.getElementById('btnCloseModal').addEventListener('click', closeModal);
    document.getElementById('modalBackdrop').addEventListener('click', (e) => {
      if (e.target.id === 'modalBackdrop') closeModal();
    });

    // Website APK Download & PWA Install Flow (Website only; Android app stays Play-compliant)
    const ANDROID_APK_PATH = '/downloads/rento.apk';
    const GITHUB_RELEASES_URL = 'https://github.com/aviator1226/aviator1226_Rento/releases/latest';

    async function handleDownloadApkClick() {
      let hasHostedApk = false;
      try {
        const res = await fetch(ANDROID_APK_PATH, { method: 'HEAD' });
        if (res.ok) {
          const contentType = (res.headers.get('content-type') || '').toLowerCase();
          // Ensure Netlify SPA redirect didn't return index.html
          if (!contentType.includes('text/html')) {
            hasHostedApk = true;
          }
        }
      } catch {
        hasHostedApk = false;
      }

      if (hasHostedApk) {
        const a = document.createElement('a');
        a.href = ANDROID_APK_PATH;
        a.download = 'Rento.apk';
        document.body.appendChild(a);
        a.click();
        a.remove();
        showToast('Downloading Rento Android APK…');
        return;
      }

      const canInstallPwa = Boolean(state.deferredInstallPrompt);
      const body = openModal(
        'Download Rento Android App',
        `
          <div style="text-align:center;padding:8px 4px;">
            <img src="/assets/ic_rental_logo.jpg" alt="Rento App" style="width:76px;height:76px;border-radius:20px;border:2px solid #FBBF24;object-fit:cover;margin-bottom:10px;" />
            <h3 style="margin:0 0 6px;color:var(--emerald-primary);">RENTO — Android App (APK)</h3>
            <p style="margin:0 0 16px;color:var(--text-muted);font-size:14px;line-height:1.5;">
              Browse Mkan, Apartments &amp; Dukan in your city with direct Call &amp; WhatsApp and zero commission.
            </p>
            <div style="display:flex;flex-direction:column;gap:10px;">
              <a class="apk-btn-gold" style="justify-content:center;min-height:48px;" href="${GITHUB_RELEASES_URL}" target="_blank" rel="noopener">
                ⬇️ Download Rento APK (GitHub Releases)
              </a>
              ${
                canInstallPwa
                  ? '<button type="button" id="btnModalInstallPwa" class="btn-primary" style="min-height:46px;">⚡ Instant Install Web App</button>'
                  : ''
              }
            </div>
            <p style="margin:14px 0 0;font-size:12px;color:var(--text-muted);">
              Tip: You can also upload <code>rento.apk</code> to <code>web/downloads/rento.apk</code> on Netlify for instant 1-tap direct APK downloads.
            </p>
          </div>
        `
      );
      body.querySelector('#btnModalInstallPwa')?.addEventListener('click', () => {
        closeModal();
        triggerInstall();
      });
    }

    ['btnDownloadApkTop', 'btnDownloadApkProfile'].forEach((id) => {
      document.getElementById(id)?.addEventListener('click', handleDownloadApkClick);
    });

    function removeNetlifyPreviewBadge() {
      document
        .querySelectorAll('netlify-deploy-preview, [data-netlify-deploy-preview], #__netlify-drawer, #netlify-deploy-preview')
        .forEach((el) => el.remove());
      document.querySelectorAll('a, div, aside').forEach((el) => {
        if (el.children.length <= 4 && /powered by netlify/i.test(el.textContent || '')) {
          const style = window.getComputedStyle(el);
          if (style.position === 'fixed') el.remove();
        }
      });
    }
    removeNetlifyPreviewBadge();
    if ('MutationObserver' in window) {
      const mo = new MutationObserver(removeNetlifyPreviewBadge);
      mo.observe(document.body, { childList: true });
      setTimeout(() => mo.disconnect(), 8000);
    }

    // PWA Install Prompt
    window.addEventListener('beforeinstallprompt', (e) => {
      e.preventDefault();
      state.deferredInstallPrompt = e;
      ['btnInstallPwaTop', 'btnInstallPwaHero', 'btnInstallFromProfile'].forEach((id) => {
        document.getElementById(id)?.classList.remove('hidden');
      });
    });

    const triggerInstall = async () => {
      if (!state.deferredInstallPrompt) return;
      state.deferredInstallPrompt.prompt();
      await state.deferredInstallPrompt.userChoice;
      state.deferredInstallPrompt = null;
      ['btnInstallPwaTop', 'btnInstallPwaHero', 'btnInstallFromProfile'].forEach((id) => {
        document.getElementById(id)?.classList.add('hidden');
      });
    };
    document.getElementById('btnInstallPwaTop')?.addEventListener('click', triggerInstall);
    document.getElementById('btnInstallPwaHero')?.addEventListener('click', triggerInstall);
    document.getElementById('btnInstallFromProfile')?.addEventListener('click', triggerInstall);
  }

  // --- Boot ---
  async function init() {
    state.posts = loadPosts();
    bindEvents();
    renderFiltersUi();
    renderHomeFeed();

    try {
      const res = await fetch('/data/world_locations.json');
      if (res.ok) {
        state.countries = await res.json();
        document.getElementById('heroSubtitle').textContent =
          `Find Mkan, Apartments & Dukan in ${Math.max(state.countries.length, 300)}+ Countries`;
        document.getElementById('btnFilterCountry').textContent =
          `🌍 Country (${Math.max(state.countries.length, 300)}+)`;
      }
    } catch {
      state.countries = [
        { name: 'Pakistan', iso2: 'PK', flag: '🇵🇰', dialCode: '+92', currencyCode: 'PKR', currencySymbol: 'Rs', cities: ['Karachi', 'Lahore', 'Islamabad'] },
        { name: 'United Arab Emirates', iso2: 'AE', flag: '🇦🇪', dialCode: '+971', currencyCode: 'AED', currencySymbol: 'AED', cities: ['Dubai', 'Abu Dhabi'] }
      ];
    }

    resetPostForm();
    detectAndApplyDeviceLocality();

    const sentinel = document.getElementById('feedSentinel');
    if (sentinel && 'IntersectionObserver' in window) {
      feedObserver = new IntersectionObserver(
        (entries) => {
          if (entries.some((e) => e.isIntersecting)) {
            appendNextFeedBatch();
          }
        },
        { rootMargin: '400px 0px' }
      );
      feedObserver.observe(sentinel);
    } else if (sentinel) {
      sentinel.addEventListener('click', appendNextFeedBatch);
    }

    // Boot Splash Screen dismiss smoothly
    setTimeout(() => {
      const splash = document.getElementById('rentoSplash');
      if (splash) {
        splash.classList.add('fade-out');
        setTimeout(() => splash.remove(), 360);
      }
    }, 650);

    if ('serviceWorker' in navigator) {
      navigator.serviceWorker.register('/sw.js').catch(() => {});
    }
  }

  document.addEventListener('DOMContentLoaded', init);
})();
