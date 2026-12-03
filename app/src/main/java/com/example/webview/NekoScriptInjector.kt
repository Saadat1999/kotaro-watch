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
                    background: var(--kotaro-bg) !important;
                  }
                  html[data-kotaro-in-room="true"] ::-webkit-scrollbar {
                    width: 5px;
                    height: 5px;
                  }
                  html[data-kotaro-in-room="true"] ::-webkit-scrollbar-thumb {
                    background: rgba(167, 121, 232, 0.45);
                    border-radius: 999px;
                  }
                  html[data-kotaro-in-room="true"][data-kotaro-mode="portrait"] .kotaro-room-root {
                    display: flex !important;
                    flex-direction: column !important;
                    width: 100% !important;
                    height: 100% !important;
                    overflow: hidden !important;
                  }
                  html[data-kotaro-in-room="true"][data-kotaro-mode="portrait"] .kotaro-video-stage {
                    position: relative !important;
                    width: 100% !important;
                    aspect-ratio: 16 / 9 !important;
                    height: auto !important;
                    max-height: 56.25vw !important;
                    min-height: 180px !important;
                    flex: 0 0 auto !important;
                    background: #0F0B18 !important;
                    overflow: hidden !important;
                  }
                  html[data-kotaro-in-room="true"][data-kotaro-mode="portrait"] .kotaro-video-stage video {
                    width: 100% !important;
                    height: 100% !important;
                    object-fit: contain !important;
                  }
                  html[data-kotaro-in-room="true"][data-kotaro-mode="portrait"] .kotaro-chat-panel {
                    position: relative !important;
                    flex: 1 1 auto !important;
                    min-height: 0 !important;
                    width: 100% !important;
                    max-width: 100% !important;
                    display: flex !important;
                    flex-direction: column !important;
                    border-left: none !important;
                    border-top: 1px solid rgba(185, 163, 232, 0.3) !important;
                  }
                  html[data-kotaro-in-room="true"][data-kotaro-mode="fullscreen"] .kotaro-room-root {
                    display: flex !important;
                    flex-direction: row !important;
                    width: 100vw !important;
                    height: 100vh !important;
                    overflow: hidden !important;
                    background: #09070F !important;
                  }
                  html[data-kotaro-in-room="true"][data-kotaro-mode="fullscreen"] .kotaro-video-stage {
                    position: fixed !important;
                    inset: 0 !important;
                    width: 100vw !important;
                    height: 100vh !important;
                    max-height: 100vh !important;
                    z-index: 10 !important;
                    background: #09070F !important;
                  }
                  html[data-kotaro-in-room="true"][data-kotaro-mode="fullscreen"] .kotaro-video-stage video {
                    width: 100% !important;
                    height: 100% !important;
                    object-fit: contain !important;
                  }
                  html[data-kotaro-in-room="true"][data-kotaro-mode="fullscreen"] .kotaro-chat-panel {
                    display: none !important;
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
}
