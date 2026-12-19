package com.example.browser

/**
 * Safe JavaScript snippets evaluated on active WebView pages for:
 * - Reader Mode article extraction
 * - Page text extraction (for offline summarizer & language detection)
 * - Selected text extraction
 * - Video & caption/textTrack detection for live Hindi subtitle translation
 * - Optional video audio muting / ducking in Dubbing mode
 */
object PageInspector {
    const val JS_DETECT_VIDEO = """
        (function() {
            var vids = document.querySelectorAll('video');
            var hasYt = location.hostname.indexOf('youtube.') !== -1 && (location.pathname.indexOf('/watch') !== -1 || location.pathname.indexOf('/shorts') !== -1);
            return (vids && vids.length > 0) || hasYt;
        })();
    """

    const val JS_EXTRACT_READER = """
        (function() {
            var title = document.title || '';
            var main = document.querySelector('article') || document.querySelector('main') || document.body;
            if (!main) return JSON.stringify({title: title, text: ''});
            var clone = main.cloneNode(true);
            var junk = clone.querySelectorAll('script,style,nav,header,footer,aside,noscript,iframe,svg,button,form');
            junk.forEach(function(n){ n.remove(); });
            var paras = [];
            clone.querySelectorAll('h1,h2,h3,p,li,blockquote').forEach(function(el){
                var t = (el.innerText || '').trim();
                if (t.length > 25) paras.push(t);
            });
            var text = paras.length > 0 ? paras.join('\n\n') : (clone.innerText || '').trim();
            return JSON.stringify({title: title, text: text.slice(0, 18000)});
        })();
    """

    const val JS_EXTRACT_PLAIN_TEXT = """
        (function() {
            var t = document.body ? (document.body.innerText || '') : '';
            return t.replace(/\s+/g, ' ').trim().slice(0, 12000);
        })();
    """

    const val JS_GET_SELECTION = """
        (function() {
            var s = window.getSelection ? window.getSelection().toString() : '';
            return (s || '').trim().slice(0, 4000);
        })();
    """

    const val JS_MUTE_VIDEOS_FMT = """
        (function() {
            var muted = %b;
            document.querySelectorAll('video').forEach(function(v) {
                try {
                    if (muted) {
                        if (v.dataset.sbOrigVol === undefined) v.dataset.sbOrigVol = String(v.volume);
                        v.volume = 0.08;
                    } else {
                        v.volume = v.dataset.sbOrigVol !== undefined ? parseFloat(v.dataset.sbOrigVol) : 1.0;
                    }
                } catch(e) {}
            });
            return true;
        })();
    """

    /**
     * Reads accessible captions/subtitles from:
     * 1) HTML5 <video> active textTrack cues
     * 2) Common accessible DOM caption containers (.ytp-caption-segment, .vjs-text-track-display, [class*="caption"])
     * Returns the latest visible caption string (never invents fake text).
     */
    const val JS_POLL_CAPTIONS = """
        (function() {
            var out = [];
            try {
                document.querySelectorAll('video').forEach(function(v) {
                    if (v.textTracks) {
                        for (var i = 0; i < v.textTracks.length; i++) {
                            var track = v.textTracks[i];
                            if (track && track.activeCues && track.activeCues.length > 0) {
                                for (var j = 0; j < track.activeCues.length; j++) {
                                    var c = track.activeCues[j];
                                    if (c && c.text) out.push(String(c.text).replace(/<[^>]+>/g, ' ').trim());
                                }
                            }
                        }
                    }
                });
            } catch(e) {}
            if (out.length === 0) {
                var selectors = ['.ytp-caption-segment', '.caption-window', '.vjs-text-track-display', '.jw-text-track-display', '[data-purpose="captions-cue-text"]'];
                for (var s = 0; s < selectors.length; s++) {
                    var nodes = document.querySelectorAll(selectors[s]);
                    if (nodes && nodes.length > 0) {
                        nodes.forEach(function(n) {
                            var tx = (n.innerText || '').trim();
                            if (tx.length > 1) out.push(tx);
                        });
                        if (out.length > 0) break;
                    }
                }
            }
            return out.join(' ').replace(/\s+/g, ' ').trim().slice(0, 500);
        })();
    """
}
