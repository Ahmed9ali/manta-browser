package com.manta.browser.web.bridge

import com.manta.browser.web.BrowserWebView

import android.webkit.JavascriptInterface
import android.webkit.WebView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class RegexFindBridge(
    private val webView: WebView,
    private val onFindResult: (Int, Int) -> Unit
) {

    private val mainScope = CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.Main)
    private var isRegexMode = false

    fun setRegexMode(enabled: Boolean) {
        isRegexMode = enabled
        clearMatches()
    }

    fun getRegexMode(): Boolean {
        return isRegexMode
    }

    fun find(query: String) {
        if (!isRegexMode) {
            webView.findAllAsync(query)
            return
        }

        val quotedQuery = JSONObject.quote(query)

        // Inject and execute JS for Regex finding
        val js = """
            (function() {
                // Clear previous highlights
                const existing = document.querySelectorAll('mark.manta-regex-highlight');
                existing.forEach(el => {
                    const parent = el.parentNode;
                    if (parent) {
                        parent.replaceChild(document.createTextNode(el.textContent), el);
                        parent.normalize();
                    }
                });

                const queryStr = $quotedQuery;
                if (!queryStr) {
                    if (window.RegexFindBridge && window.RegexFindBridge.reportResult) {
                        window.RegexFindBridge.reportResult(0, 0);
                    }
                    return "0,0";
                }

                let regex;
                try {
                    regex = new RegExp(queryStr, "gi");
                } catch(e) {
                    if (window.RegexFindBridge && window.RegexFindBridge.reportResult) {
                        window.RegexFindBridge.reportResult(0, 0);
                    }
                    return "0,0";
                }

                const MAX_MATCHES = 2000;
                let matchCount = 0;
                
                function walk(node) {
                    if (matchCount >= MAX_MATCHES) return;
                    if (node.nodeType === 3) {
                        const text = node.nodeValue;
                        let match;
                        let lastIndex = 0;
                        const fragments = [];
                        
                        while (matchCount < MAX_MATCHES && (match = regex.exec(text)) !== null) {
                            if (match.index === regex.lastIndex) {
                                regex.lastIndex++;
                            }
                            if (match[0].length === 0) continue;
                            
                            matchCount++;
                            
                            const before = text.substring(lastIndex, match.index);
                            if (before) {
                                fragments.push(document.createTextNode(before));
                            }
                            
                            const mark = document.createElement('mark');
                            mark.className = 'manta-regex-highlight';
                            mark.style.backgroundColor = 'yellow';
                            mark.style.color = 'black';
                            mark.id = 'manta-regex-match-' + matchCount;
                            mark.textContent = match[0];
                            fragments.push(mark);
                            
                            lastIndex = match.index + match[0].length;
                        }
                        
                        if (fragments.length > 0) {
                            const after = text.substring(lastIndex);
                            if (after) {
                                fragments.push(document.createTextNode(after));
                            }
                            
                            const parent = node.parentNode;
                            if (parent) {
                                fragments.forEach(frag => {
                                    parent.insertBefore(frag, node);
                                });
                                parent.removeChild(node);
                            }
                        }
                    } else if (node.nodeType === 1 && node.nodeName !== 'SCRIPT' && node.nodeName !== 'STYLE' && node.nodeName !== 'MARK') {
                        // avoid changing DOM while iterating childNodes by copying them to an array
                        const children = Array.from(node.childNodes);
                        for (let i = 0; i < children.length; i++) {
                            if (matchCount >= MAX_MATCHES) break;
                            walk(children[i]);
                        }
                    }
                }
                
                if (document.body) {
                    walk(document.body);
                }
                
                window.mantaRegexMatchCount = matchCount;
                window.mantaRegexActiveIndex = matchCount > 0 ? 1 : 0;
                
                window.mantaHighlightActive = function() {
                    const marks = document.querySelectorAll('mark.manta-regex-highlight');
                    marks.forEach(el => {
                        el.style.backgroundColor = 'yellow';
                    });
                    
                    const active = document.getElementById('manta-regex-match-' + window.mantaRegexActiveIndex);
                    if (active) {
                        active.style.backgroundColor = 'orange';
                        active.scrollIntoView({behavior: 'smooth', block: 'center'});
                    }
                };

                if (matchCount > 0 && typeof window.mantaHighlightActive === 'function') {
                    window.mantaHighlightActive();
                }
                if (window.RegexFindBridge && window.RegexFindBridge.reportResult) {
                    window.RegexFindBridge.reportResult(window.mantaRegexActiveIndex, window.mantaRegexMatchCount);
                }
                return window.mantaRegexActiveIndex + "," + window.mantaRegexMatchCount;
            })();
        """.trimIndent()

        webView.evaluateJavascript(js) { rawResult ->
            parseEvalResult(rawResult)
        }
    }

    fun findNext(forward: Boolean) {
        if (!isRegexMode) {
            webView.findNext(forward)
            return
        }

        val js = """
            (function() {
                if (window.mantaRegexMatchCount && window.mantaRegexMatchCount > 0) {
                    if ($forward) {
                        window.mantaRegexActiveIndex++;
                        if (window.mantaRegexActiveIndex > window.mantaRegexMatchCount) {
                            window.mantaRegexActiveIndex = 1;
                        }
                    } else {
                        window.mantaRegexActiveIndex--;
                        if (window.mantaRegexActiveIndex < 1) {
                            window.mantaRegexActiveIndex = window.mantaRegexMatchCount;
                        }
                    }
                    if (typeof window.mantaHighlightActive === 'function') {
                        window.mantaHighlightActive();
                    }
                    if (window.RegexFindBridge && window.RegexFindBridge.reportResult) {
                        window.RegexFindBridge.reportResult(window.mantaRegexActiveIndex, window.mantaRegexMatchCount);
                    }
                    return window.mantaRegexActiveIndex + "," + window.mantaRegexMatchCount;
                }
                return "0,0";
            })();
        """.trimIndent()
        webView.evaluateJavascript(js) { rawResult ->
            parseEvalResult(rawResult)
        }
    }

    private fun parseEvalResult(rawResult: String?) {
        val cleaned = rawResult?.trim()?.removeSurrounding("\"") ?: return
        val parts = cleaned.split(",")
        if (parts.size == 2) {
            val activeIndex = parts[0].toIntOrNull() ?: 0
            val matchCount = parts[1].toIntOrNull() ?: 0
            onFindResult(activeIndex, matchCount)
        }
    }
    
    fun clearMatches() {
        webView.clearMatches()
        val js = """
            (function() {
                const existing = document.querySelectorAll('mark.manta-regex-highlight');
                existing.forEach(el => {
                    const parent = el.parentNode;
                    if (parent) {
                        parent.replaceChild(document.createTextNode(el.textContent), el);
                        parent.normalize();
                    }
                });
                window.mantaRegexMatchCount = 0;
                window.mantaRegexActiveIndex = 0;
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    @JavascriptInterface
    fun reportResult(activeIndex: Int, matchCount: Int) {
        mainScope.launch {
            onFindResult(activeIndex, matchCount)
        }
    }
}
