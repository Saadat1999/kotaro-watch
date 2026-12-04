package com.example.webview

import org.json.JSONObject

object NekoScriptInjector {

    fun buildSyncScript(isDark: Boolean, isFullscreen: Boolean): String {
        val mode = if (isFullscreen) "fullscreen" else "portrait"
        val theme = if (isDark) "dark" else "light"
        return """
            (function() {
              try {
                const MODE = ${JSONObject.quote(mode)};
                const THEME = ${JSONObject.quote(theme)};
                window.__kotaroState = { mode: MODE, theme: THEME };

                const STYLE_ID = 'kotaro-watch-adaptive-style';
                let styleEl = document.getElementById(STYLE_ID);
                if (!styleEl) {
                  styleEl = document.createElement('style');
                  styleEl.id = STYLE_ID;
                  document.head.appendChild(styleEl);
                }

                styleEl.textContent = `
                  html[data-kotaro-theme="light"] {
                    --kotaro-bg: #F5F0FC;
                    --kotaro-surface: #FFFFFF;
                    --kotaro-surface-soft: #ECE3FA;
                    --kotaro-accent: #7651B8;
                    --kotaro-text: #231938;
                  }
                  html[data-kotaro-theme="dark"] {
                    --kotaro-bg: #171322;
                    --kotaro-surface: #221C35;
                    --kotaro-surface-soft: #2D2545;
                    --kotaro-accent: #A779E8;
                    --kotaro-text: #F3EEFC;
                  }
                  html[data-kotaro-in-room="true"],
                  html[data-kotaro-in-room="true"] body {
                    margin: 0 !important;
                    padding: 0 !important;
                    width: 100% !important;
                    height: 100% !important;
                    overflow: hidden !important;
                    background: #09070F !important;
                  }
                  html[data-kotaro-in-room="true"] .kotaro-room-root {
                    display: flex !important;
                    flex-direction: column !important;
                    width: 100% !important;
                    height: 100% !important;
                    overflow: hidden !important;
                    background: #09070F !important;
                  }
                  html[data-kotaro-in-room="true"][data-kotaro-mode="portrait"] .kotaro-video-stage {
                    position: relative !important;
                    flex: 1 1 auto !important;
                    min-height: 0 !important;
                    width: 100% !important;
                    height: 100% !important;
                    background: #09070F !important;
                    overflow: hidden !important;
                  }
                  html[data-kotaro-in-room="true"][data-kotaro-mode="fullscreen"] .kotaro-video-stage {
                    position: fixed !important;
                    inset: 0 !important;
                    width: 100% !important;
                    height: 100% !important;
                    max-height: 100% !important;
                    z-index: 10 !important;
                    background: #09070F !important;
                    overflow: hidden !important;
                  }
                  html[data-kotaro-in-room="true"] .kotaro-video-stage video {
                    width: 100% !important;
                    height: 100% !important;
                    object-fit: contain !important;
                  }
                  html[data-kotaro-in-room="true"] .kotaro-video-stage .video-menu,
                  html[data-kotaro-in-room="true"] .kotaro-video-stage [class*="overlay"] button,
                  html[data-kotaro-in-room="true"] .kotaro-video-stage [class*="controls"] button {
                    margin: 2px !important;
                  }
                  html[data-kotaro-in-room="true"] .kotaro-chat-panel {
                    position: fixed !important;
                    left: -9999px !important;
                    top: 0 !important;
                    width: 320px !important;
                    height: 400px !important;
                    opacity: 0 !important;
                    pointer-events: none !important;
                  }
                `;

                document.documentElement.setAttribute('data-kotaro-theme', THEME);
                document.documentElement.setAttribute('data-kotaro-mode', MODE);

                function findChatInput() {
                  const selectors = [
                    'textarea[placeholder*="message" i]',
                    'textarea[placeholder*="chat" i]',
                    'input[placeholder*="message" i]',
                    'input[placeholder*="chat" i]',
                    '[class*="chat" i] textarea',
                    '[class*="chat" i] input[type="text"]',
                    '[class*="chat" i] input:not([type])',
                    'aside textarea',
                    'aside input[type="text"]'
                  ];
                  for (const sel of selectors) {
                    const el = document.querySelector(sel);
                    if (el && !el.disabled) return el;
                  }
                  return null;
                }

                function findActiveVideo() {
                  return Array.from(document.querySelectorAll('video')).find((v) => {
                    const r = v.getBoundingClientRect();
                    return r.width > 40 && r.height > 40;
                  }) || document.querySelector('video');
                }

                function findVideoStage(video) {
                  if (!video) return null;
                  let cur = video.parentElement;
                  let best = cur;
                  while (cur && cur !== document.body) {
                    const rect = cur.getBoundingClientRect();
                    const hasChatInside = !!cur.querySelector('[class*="chat" i] textarea, [class*="chat" i] input');
                    if (hasChatInside) break;
                    if (rect.width > 120 && rect.height > 80) {
                      best = cur;
                    }
                    cur = cur.parentElement;
                  }
                  return best;
                }

                function findChatPanel(chatInput, videoStage) {
                  if (!chatInput) return null;
                  let cur = chatInput.parentElement;
                  let best = null;
                  while (cur && cur !== document.body) {
                    if (videoStage && (cur === videoStage || cur.contains(videoStage))) break;
                    const cls = (cur.className || '').toString().toLowerCase();
                    const tag = cur.tagName.toLowerCase();
                    if (
                      tag === 'aside' ||
                      cls.includes('side') ||
                      cls.includes('chat') ||
                      cls.includes('panel') ||
                      cls.includes('drawer')
                    ) {
                      best = cur;
                    }
                    cur = cur.parentElement;
                  }
                  return best || chatInput.closest('form')?.parentElement || chatInput.parentElement;
                }

                function findRoomRoot(videoStage, chatPanel) {
                  if (!videoStage || !chatPanel) return null;
                  let cur = videoStage.parentElement;
                  while (cur && cur !== document.documentElement) {
                    if (cur.contains(chatPanel)) return cur;
                    cur = cur.parentElement;
                  }
                  return null;
                }

                function extractMessages(chatPanel) {
                  if (!chatPanel) return [];
                  const candidateSelectors = [
                    '[class*="message" i]',
                    '[class*="chat-item" i]',
                    '[class*="chatLine" i]',
                    '[data-testid*="message" i]',
                    'ul > li'
                  ];
                  let nodes = [];
                  for (const sel of candidateSelectors) {
                    const found = Array.from(chatPanel.querySelectorAll(sel));
                    if (found.length > 0) {
                      nodes = found;
                      break;
                    }
                  }
                  if (nodes.length === 0) {
                    const scroller = Array.from(chatPanel.querySelectorAll('div, ul')).find((el) => {
                      const style = window.getComputedStyle(el);
                      return (style.overflowY === 'auto' || style.overflowY === 'scroll') &&
                             !el.querySelector('textarea, input');
                    });
                    if (scroller) {
                      nodes = Array.from(scroller.children);
                    }
                  }

                  const results = [];
                  const recent = nodes.slice(-80);
                  recent.forEach((node, idx) => {
                    if (node.querySelector('textarea, input')) return;
                    const authorEl = node.querySelector('[class*="author" i], [class*="user" i], [class*="name" i], strong, b');
                    const timeEl = node.querySelector('[class*="time" i], time, small');
                    const bodyEl = node.querySelector('[class*="content" i], [class*="text" i], [class*="body" i], p, span:last-child');
                    const rawText = (node.innerText || node.textContent || '').trim();
                    if (!rawText) return;

                    let author = authorEl ? (authorEl.innerText || authorEl.textContent || '').trim() : '';
                    const timestamp = timeEl ? (timeEl.innerText || timeEl.textContent || '').trim() : '';
                    let body = bodyEl && bodyEl !== authorEl ? (bodyEl.innerText || bodyEl.textContent || '').trim() : '';

                    if (!body) {
                      body = rawText;
                      if (author && body.startsWith(author)) {
                        body = body.slice(author.length).replace(/^[:\s-]+/, '').trim();
                      }
                      if (timestamp && body.includes(timestamp)) {
                        body = body.replace(timestamp, '').trim();
                      }
                    }
                    if (!body) return;
                    results.push({
                      id: 'm_' + idx + '_' + rawText.length,
                      author: author || 'Member',
                      text: body,
                      timestamp: timestamp
                    });
                  });
                  return results;
                }

                function resolveTargetAt(normX, normY) {
                  const video = findActiveVideo();
                  if (!video) return null;
                  const rect = video.getBoundingClientRect();
                  if (rect.width <= 0 || rect.height <= 0) return null;
                  const clientX = rect.left + rect.width * Math.max(0.01, Math.min(0.99, normX));
                  const clientY = rect.top + rect.height * Math.max(0.01, Math.min(0.99, normY));
                  const hit = document.elementFromPoint(clientX, clientY);
                  const target = (hit && (hit === video || video.contains(hit) || hit.contains(video)))
                    ? hit
                    : (video.parentElement || video);
                  return { target: target, clientX: clientX, clientY: clientY };
                }

                window.__kotaroMouseMove = function(normX, normY) {
                  const res = resolveTargetAt(normX, normY);
                  if (!res) return;
                  const opts = {
                    bubbles: true,
                    cancelable: true,
                    view: window,
                    clientX: res.clientX,
                    clientY: res.clientY,
                    pointerId: 1,
                    pointerType: 'mouse',
                    isPrimary: true
                  };
                  try { res.target.dispatchEvent(new PointerEvent('pointermove', opts)); } catch (e) {}
                  res.target.dispatchEvent(new MouseEvent('mousemove', opts));
                };

                window.__kotaroMouseClick = function(normX, normY, button) {
                  const res = resolveTargetAt(normX, normY);
                  if (!res) return;
                  const btn = button || 0;
                  const buttons = btn === 2 ? 2 : 1;
                  const baseOpts = {
                    bubbles: true,
                    cancelable: true,
                    view: window,
                    clientX: res.clientX,
                    clientY: res.clientY,
                    button: btn,
                    buttons: buttons,
                    pointerId: 1,
                    pointerType: 'mouse',
                    isPrimary: true
                  };
                  try { res.target.dispatchEvent(new PointerEvent('pointermove', baseOpts)); } catch (e) {}
                  res.target.dispatchEvent(new MouseEvent('mousemove', baseOpts));
                  try { res.target.dispatchEvent(new PointerEvent('pointerdown', baseOpts)); } catch (e) {}
                  res.target.dispatchEvent(new MouseEvent('mousedown', baseOpts));
                  const upOpts = Object.assign({}, baseOpts, { buttons: 0 });
                  try { res.target.dispatchEvent(new PointerEvent('pointerup', upOpts)); } catch (e) {}
                  res.target.dispatchEvent(new MouseEvent('mouseup', upOpts));
                  if (btn === 2) {
                    res.target.dispatchEvent(new MouseEvent('contextmenu', upOpts));
                  } else {
                    res.target.dispatchEvent(new MouseEvent('click', upOpts));
                  }
                };

                window.__kotaroMouseWheel = function(normX, normY, deltaY) {
                  const res = resolveTargetAt(normX, normY);
                  if (!res) return;
                  res.target.dispatchEvent(new WheelEvent('wheel', {
                    bubbles: true,
                    cancelable: true,
                    view: window,
                    clientX: res.clientX,
                    clientY: res.clientY,
                    deltaY: deltaY,
                    deltaMode: 0
                  }));
                };

                window.__kotaroToggleControl = function() {
                  const selectors = [
                    'header button',
                    'nav button',
                    '[class*="header" i] button',
                    '[class*="control" i] button'
                  ];
                  for (const sel of selectors) {
                    const btns = Array.from(document.querySelectorAll(sel));
                    const controlBtn = btns.find((b) => {
                      const title = (b.title || b.getAttribute('aria-label') || '').toLowerCase();
                      const html = (b.innerHTML || '').toLowerCase();
                      return title.includes('control') || title.includes('mouse') || html.includes('mouse');
                    });
                    if (controlBtn) {
                      controlBtn.click();
                      return true;
                    }
                  }
                  return false;
                };

                function syncKotaroDom() {
                  const video = Array.from(document.querySelectorAll('video')).find((v) => {
                    const r = v.getBoundingClientRect();
                    return r.width > 40 && r.height > 40;
                  });
                  const chatInput = findChatInput();
                  const hasPasswordLogin = !!document.querySelector('input[type="password"]');
                  const inRoom = !!video && !hasPasswordLogin;

                  document.documentElement.setAttribute('data-kotaro-in-room', inRoom ? 'true' : 'false');

                  let chatPanel = null;
                  if (inRoom) {
                    const videoStage = findVideoStage(video);
                    chatPanel = findChatPanel(chatInput, videoStage);
                    const roomRoot = findRoomRoot(videoStage, chatPanel);
                    if (videoStage && !videoStage.classList.contains('kotaro-video-stage')) {
                      videoStage.classList.add('kotaro-video-stage');
                    }
                    if (chatPanel && !chatPanel.classList.contains('kotaro-chat-panel')) {
                      chatPanel.classList.add('kotaro-chat-panel');
                    }
                    if (roomRoot && !roomRoot.classList.contains('kotaro-room-root')) {
                      roomRoot.classList.add('kotaro-room-root');
                    }
                  }

                  const messages = extractMessages(chatPanel);
                  if (window.KotaroBridge && window.KotaroBridge.onRoomSnapshot) {
                    window.KotaroBridge.onRoomSnapshot(JSON.stringify({
                      inRoom: inRoom,
                      hasChatInput: !!chatInput,
                      messages: messages
                    }));
                  }
                }

                window.__kotaroSendMessage = function(text) {
                  const input = findChatInput();
                  if (!input || !text) return false;
                  input.focus();
                  const proto = input.tagName === 'TEXTAREA'
                    ? window.HTMLTextAreaElement.prototype
                    : window.HTMLInputElement.prototype;
                  const setter = Object.getOwnPropertyDescriptor(proto, 'value')?.set;
                  if (setter) {
                    setter.call(input, text);
                  } else {
                    input.value = text;
                  }
                  input.dispatchEvent(new Event('input', { bubbles: true }));
                  input.dispatchEvent(new Event('change', { bubbles: true }));

                  const form = input.closest('form');
                  const submitBtn = form
                    ? form.querySelector('button[type="submit"], button:not([type="button"])')
                    : input.parentElement?.querySelector('button');

                  input.dispatchEvent(new KeyboardEvent('keydown', {
                    key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true, cancelable: true
                  }));
                  input.dispatchEvent(new KeyboardEvent('keypress', {
                    key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true, cancelable: true
                  }));
                  input.dispatchEvent(new KeyboardEvent('keyup', {
                    key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true
                  }));

                  if (form && form.requestSubmit) {
                    try { form.requestSubmit(); } catch (e) {}
                  } else if (submitBtn) {
                    submitBtn.click();
                  }
                  setTimeout(syncKotaroDom, 150);
                  return true;
                };

                if (!window.__kotaroObserverInstalled) {
                  window.__kotaroObserverInstalled = true;
                  let timer = null;
                  const observer = new MutationObserver(() => {
                    if (timer) clearTimeout(timer);
                    timer = setTimeout(syncKotaroDom, 180);
                  });
                  if (document.body) {
                    observer.observe(document.body, { childList: true, subtree: true });
                  }
                  setInterval(syncKotaroDom, 2000);
                }

                syncKotaroDom();
              } catch (err) {
                // Keep page execution unaffected
              }
            })();
        """.trimIndent()
    }

    fun buildSendChatScript(message: String): String {
        return "window.__kotaroSendMessage && window.__kotaroSendMessage(${JSONObject.quote(message)});"
    }

    fun buildMouseMoveScript(normX: Float, normY: Float): String {
        return "window.__kotaroMouseMove && window.__kotaroMouseMove($normX, $normY);"
    }

    fun buildMouseClickScript(normX: Float, normY: Float, rightButton: Boolean = false): String {
        val button = if (rightButton) 2 else 0
        return "window.__kotaroMouseClick && window.__kotaroMouseClick($normX, $normY, $button);"
    }

    fun buildMouseWheelScript(normX: Float, normY: Float, deltaY: Float): String {
        return "window.__kotaroMouseWheel && window.__kotaroMouseWheel($normX, $normY, $deltaY);"
    }

    fun buildToggleControlScript(): String {
        return "window.__kotaroToggleControl && window.__kotaroToggleControl();"
    }
}
