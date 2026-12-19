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
            var picked = '';
            try {
                var videos = document.querySelectorAll('video');
                for (var vIdx = 0; vIdx < videos.length && !picked; vIdx++) {
                    var tracks = videos[vIdx].textTracks;
                    if (!tracks || tracks.length === 0) continue;
                    var bestTrack = null;
                    for (var i = 0; i < tracks.length; i++) {
                        var t = tracks[i];
                        if (!t || !t.activeCues || t.activeCues.length === 0) continue;
                        var lang = (t.language || '').toLowerCase();
                        if (t.mode === 'showing' && (lang === '' || lang.indexOf('en') === 0)) {
                            bestTrack = t;
                            break;
                        }
                        if (!bestTrack && t.mode === 'showing') {
                            bestTrack = t;
                        }
                        if (!bestTrack && lang.indexOf('en') === 0) {
                            bestTrack = t;
                        }
                        if (!bestTrack) {
                            bestTrack = t;
                        }
                    }
                    if (bestTrack && bestTrack.activeCues && bestTrack.activeCues.length > 0) {
                        var lastCue = bestTrack.activeCues[bestTrack.activeCues.length - 1];
                        if (lastCue && lastCue.text) {
                            picked = String(lastCue.text).replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim();
                        }
                    }
                }
            } catch(e) {}
            if (!picked) {
                var selectors = ['.ytp-caption-segment', '.caption-window', '.vjs-text-track-display', '.jw-text-track-display', '[data-purpose="captions-cue-text"]'];
                for (var s = 0; s < selectors.length; s++) {
                    var nodes = document.querySelectorAll(selectors[s]);
                    if (nodes && nodes.length > 0) {
                        var lastNode = nodes[nodes.length - 1];
                        var tx = (lastNode.innerText || '').replace(/\s+/g, ' ').trim();
                        if (tx.length > 1) {
                            picked = tx;
                            break;
                        }
                    }
                }
            }
            return picked.slice(0, 110);
        })();
    """
}
