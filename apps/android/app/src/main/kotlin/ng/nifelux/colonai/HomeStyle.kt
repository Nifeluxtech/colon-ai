package ng.nifelux.colonai

/**
 * The home page's markup, CSS and inline SVG icons (HomePage fills the <!--MARKERS-->). Deep navy with soft blue
 * glows and the Colon flame (blue and orange); private tabs are violet. No network assets.
 */
object HomeStyle {
    /** CSS variables: dark navy (Colon Browser), a light variant (Colon AI's panel in light mode), and violet for
     *  private tabs. */
    fun palette(dark: Boolean, private: Boolean): String = when {
        private && dark -> "--bg:#0B0720;--bg2:#1A1042;--card:#161033;--card2:#21174A;--line:rgba(167,139,250,.24);" +
            "--text:#F3EFFF;--muted:#A99CCB;--accent:#8B5CF6;--accent2:#B69CFF;--glow:rgba(139,92,246,.42)"
        private -> "--bg:#F6F1FF;--bg2:#E9DDFF;--card:#FFFFFF;--card2:#F1EAFF;--line:rgba(139,92,246,.22);" +
            "--text:#1E1240;--muted:#6B5B95;--accent:#7C3AED;--accent2:#7C3AED;--glow:rgba(139,92,246,.25)"
        dark -> "--bg:#050A1C;--bg2:#0B1638;--card:#0D1736;--card2:#13214C;--line:rgba(96,140,255,.22);" +
            "--text:#EEF3FF;--muted:#8C9BC6;--accent:#3D6BFF;--accent2:#7FA2FF;--glow:rgba(61,107,255,.45)"
        else -> "--bg:#F4F7FF;--bg2:#E3EBFF;--card:#FFFFFF;--card2:#EEF3FF;--line:rgba(65,105,225,.18);" +
            "--text:#0F172A;--muted:#5B6B8F;--accent:#3D6BFF;--accent2:#3D6BFF;--glow:rgba(61,107,255,.22)"
    }

    private const val FLAME = "<path fill=\"#EAF1FF\" d=\"M24 5c5 6 11 11 11 20a11 11 0 0 1-22 0c0-4 1.6-7.4 " +
        "4.2-10.2.4 3.2 2 5.3 4.4 6.3C20.7 15 21.6 9.6 24 5z\"/><path fill=\"#FF9A3D\" d=\"M24 20c2.3 3 5 5.3 5 " +
        "9.2a5 5 0 0 1-10 0c0-1.9.7-3.4 2-4.6.2 1.4.9 2.4 2 2.8-.3-2.9.1-5.2 1-7.4z\"/>"

    private fun logo(from: String, to: String) = "<svg class=\"logo\" viewBox=\"0 0 48 48\" aria-hidden=\"true\">" +
        "<defs><linearGradient id=\"lg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">" +
        "<stop offset=\"0\" stop-color=\"$from\"/>" +
        "<stop offset=\"1\" stop-color=\"$to\"/></linearGradient></defs>" +
        "<rect width=\"48\" height=\"48\" rx=\"15\" fill=\"url(#lg)\"/>$FLAME</svg>"

    val LOGO = logo("#4D7CFF", "#0B2A8F")
    val LOGO_PRIVATE = logo("#9F7AFA", "#3B1C8C")

    private fun icon(d: String) = "<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\"><path d=\"$d\"/></svg>"

    val SEARCH = icon("M15.5 14h-.79l-.28-.27A6.47 6.47 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 " +
        "4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 " +
        "11.99 14 9.5 14z")
    val ARROW = icon("M12 4l-1.41 1.41L16.17 11H4v2h12.17l-5.58 5.59L12 20l8-8z")
    val CAP = icon("M5 13.18v4L12 21l7-3.82v-4L12 17l-7-3.82zM12 3L1 9l11 6 9-4.91V17h2V9L12 3z")
    val CODE = icon("M9.4 16.6L4.8 12l4.6-4.6L8 6l-6 6 6 6 1.4-1.4zm5.2 0l4.6-4.6-4.6-4.6L16 6l6 6-6 6-1.4-1.4z")
    val SPARKLE = icon("M19 9l1.25-2.75L23 5l-2.75-1.25L19 1l-1.25 2.75L15 5l2.75 1.25L19 9zm-7.5.5L9 4 6.5 9.5 1 " +
        "12l5.5 2.5L9 20l2.5-5.5L17 12l-5.5-2.5zM19 15l-1.25 2.75L15 19l2.75 1.25L19 23l1.25-2.75L23 19l-2.75-1.25" +
        "L19 15z")
    val PLAY = icon("M8 5v14l11-7z")
    val BUBBLE = icon("M12 2a10 10 0 0 0-8.6 15.1L2 22l5-1.3A10 10 0 1 0 12 2zm0 2a8 8 0 1 1-4.1 14.9l-.3-.2-3 " +
        ".8.8-2.9-.2-.3A8 8 0 0 1 12 4z")
    val BOLT = icon("M7 2v11h3v9l7-12h-4l4-8z")
    val STAR = icon("M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z")
    val LOCK = icon("M18 8h-1V6A5 5 0 0 0 7 6v2H6a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V10a2 2 0 0 0-2-2z" +
        "m-6 9a2 2 0 1 1 0-4 2 2 0 0 1 0 4zm3.1-9H8.9V6a3.1 3.1 0 0 1 6.2 0v2z")
    private val GRID = icon("M4 4h7v7H4zm9 0h7v7h-7zM4 13h7v7H4zm9 0h7v7h-7z")
    private val HISTORY = icon("M13 3a9 9 0 0 0-9 9H1l3.89 3.89.07.14L9 12H6a7 7 0 1 1 2.06 4.94l-1.42 1.42A9 9 0 " +
        "1 0 13 3zm-1 5v5l4.28 2.54.72-1.21-3.5-2.08V8H12z")
    private val DOWNLOAD = icon("M19 9h-4V3H9v6H5l7 7 7-7zM5 18v2h14v-2H5z")
    private val TABS = icon("M3 5H1v16a2 2 0 0 0 2 2h16v-2H3V5zm18-4H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 " +
        "2-2V3a2 2 0 0 0-2-2zm0 16H7V3h14v14z")

    private const val ROBOT = "<svg class=\"bot\" viewBox=\"0 0 80 80\" aria-hidden=\"true\">" +
        "<circle cx=\"40\" cy=\"8\" r=\"4\" fill=\"#7FD3FF\"/><rect x=\"38.5\" y=\"10\" width=\"3\" height=\"8\" " +
        "fill=\"#CFE0FF\"/><rect x=\"10\" y=\"18\" width=\"60\" height=\"46\" rx=\"20\" fill=\"#EEF4FF\"/>" +
        "<rect x=\"17\" y=\"26\" width=\"46\" height=\"28\" rx=\"13\" fill=\"#0A1638\"/>" +
        "<path d=\"M27 41a5 5 0 0 1 9 0M44 41a5 5 0 0 1 9 0\" stroke=\"#5CC8FF\" stroke-width=\"3\" fill=\"none\" " +
        "stroke-linecap=\"round\"/><path d=\"M35 47q5 4 10 0\" stroke=\"#5CC8FF\" stroke-width=\"2.5\" " +
        "fill=\"none\" stroke-linecap=\"round\"/><rect x=\"4\" y=\"33\" width=\"8\" height=\"16\" rx=\"4\" " +
        "fill=\"#9DB8FF\"/><rect x=\"68\" y=\"33\" width=\"8\" height=\"16\" rx=\"4\" fill=\"#9DB8FF\"/>" +
        "<rect x=\"22\" y=\"66\" width=\"36\" height=\"14\" rx=\"7\" fill=\"#DCE7FF\"/></svg>"

    val ASSISTANT_CARD = "<a class=\"assist\" href=\"colon:assistant\">$ROBOT<div class=\"txt\">" +
        "<span class=\"pill\">${SPARKLE}Colon Assistant</span><b>Hey Colon! <i>👋</i></b>" +
        "<small>How can I help you today?</small><span class=\"cta\">Chat Now$ARROW</span></div></a>"

    private fun tool(action: String, svg: String, label: String) =
        "<a href=\"colon:$action\">$svg<span>$label</span></a>"

    val TOOLS = "<section class=\"tools\"><h2>${GRID}Browser Tools</h2><div class=\"row\">" +
        tool("bookmarks", STAR, "Bookmarks") + tool("history", HISTORY, "History") +
        tool("downloads", DOWNLOAD, "Downloads") + tool("tabs", TABS, "Tabs") +
        tool("private", LOCK, "Private") + "</div></section>"

    val TEMPLATE = """<!doctype html><html><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>New tab</title>
<style>:root{<!--VARS-->}<!--CSS--></style></head><body class="<!--MODE-->"><div class="sky" aria-hidden="true"></div>
<header class="hero"><div class="brand"><!--LOGO--><div class="word"><b>Colon</b><span>Browser</span></div>
<!--BADGE--></div><p class="tag"><!--TAG--></p></header>
<form action="https://www.google.com/search" method="get" role="search" class="search">
<label class="field">$SEARCH<input name="q" type="search" placeholder="Search or enter URL…"
aria-label="Search the web" autocomplete="off" enterkeyhint="search">
<button type="submit" class="go" aria-label="Search Google">$ARROW</button></label>
<div class="modes" role="group" aria-label="Search with"><!--MODES--></div></form>
<!--ASSISTANT-->
<section><h2>${BOLT}Quick Access</h2><div class="grid"><!--QUICK--></div></section>
<!--BOOKMARKS-->
<!--TOOLS-->
<p class="foot"><!--FOOTER--></p>
</body></html>"""

    const val CSS = """*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
html{background:var(--bg);overflow-x:hidden}body{margin:0;min-height:100vh;position:relative;overflow:hidden;
color:var(--text);
padding:28px 16px 24px;font:15px/1.4 system-ui,-apple-system,Roboto,sans-serif;
background:radial-gradient(90% 45% at 100% 0,var(--glow),transparent 70%),
radial-gradient(70% 35% at 0 30%,rgba(56,189,248,.08),transparent 70%),linear-gradient(180deg,var(--bg2),var(--bg) 55%)}
a{color:inherit;text-decoration:none}svg{fill:currentColor}
.sky{position:absolute;top:0;left:0;right:0;height:440px;pointer-events:none;
background:radial-gradient(circle at 112% -8%,rgba(127,162,255,.16) 0 46%,transparent 46.4%),
radial-gradient(circle at 100% 0,var(--glow),transparent 62%)}
.hero{position:relative;max-width:560px;margin:0 auto 18px}.brand{display:flex;align-items:center;gap:14px}
.logo{width:60px;height:60px;flex:none;filter:drop-shadow(0 8px 22px var(--glow))}
.word b{display:block;font-size:34px;line-height:1;font-weight:800;letter-spacing:-.02em}
.word span{display:block;font-size:20px;font-weight:600;color:var(--accent2);margin-top:2px}
.badge{margin-left:auto;display:inline-flex;align-items:center;gap:6px;padding:6px 12px;border-radius:999px;
background:var(--card2);border:1px solid var(--line);font-size:12px;font-weight:600}.badge svg{width:14px;height:14px}
.tag{margin:12px 0 0;font-style:italic;font-weight:500;color:var(--accent2);display:inline-block}
.tag:after{content:"";display:block;width:70%;height:2px;margin:6px 0 0 30%;border-radius:2px;
background:linear-gradient(90deg,transparent,var(--accent))}
.search,section,.assist,.foot{position:relative;max-width:560px;margin-left:auto;margin-right:auto}
.field{display:flex;align-items:center;gap:10px;height:56px;padding:0 6px 0 18px;border-radius:999px;
background:var(--card);border:1px solid var(--line);box-shadow:0 0 0 1px rgba(61,107,255,.08),0 10px 30px
rgba(0,0,0,.25)}.field:focus-within{border-color:var(--accent);box-shadow:0 0 0 3px var(--glow)}
.field>svg{width:22px;height:22px;flex:none;color:var(--muted)}
.field input{flex:1;min-width:0;height:100%;border:0;background:none;color:var(--text);font-size:16px;outline:none}
.field input::placeholder{color:var(--muted)}.field input::-webkit-search-cancel-button{display:none}
.go{flex:none;width:44px;height:44px;border:0;border-radius:50%;display:grid;place-items:center;color:#fff;
background:linear-gradient(135deg,var(--accent2),var(--accent))}.go svg{width:20px;height:20px}
.modes{display:flex;gap:6px;margin-top:12px;padding:4px;border-radius:20px;background:var(--card);
border:1px solid var(--line)}
.modes button{flex:1;min-width:0;display:flex;align-items:center;justify-content:center;gap:7px;padding:8px 4px;
border:0;border-radius:16px;background:var(--card2);color:var(--text);font:inherit;text-align:left}
.modes button:active{background:linear-gradient(135deg,var(--accent),var(--accent2));color:#fff}
.modes svg{width:20px;height:20px;flex:none;color:var(--accent2)}.modes span{min-width:0}
.modes b{display:block;font-size:13px}
.modes small{display:block;font-size:10px;opacity:.7;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.assist{display:flex;align-items:center;gap:12px;margin-top:16px;padding:14px 16px 14px 10px;border-radius:24px;
color:#fff;overflow:hidden;background:radial-gradient(80% 120% at 100% 0,rgba(127,162,255,.55),transparent 60%),
linear-gradient(120deg,#1638B8,#2F5BFF 60%,#1A3FD0);box-shadow:0 14px 34px var(--glow)}
.private .assist{background:radial-gradient(80% 120% at 100% 0,rgba(196,170,255,.5),transparent 60%),
linear-gradient(120deg,#3A1A8C,#7C4DFF 60%,#4A23A8)}
.bot{width:84px;height:84px;flex:none;filter:drop-shadow(0 6px 12px rgba(0,0,0,.3))}.txt{min-width:0}
.pill{display:inline-flex;align-items:center;gap:6px;padding:4px 10px;border-radius:999px;font-size:12px;
background:rgba(8,15,48,.35);border:1px solid rgba(255,255,255,.25)}.pill svg{width:13px;height:13px}
.txt b{display:block;font-size:21px;margin-top:6px}.txt b i{font-style:normal}
.txt small{display:block;font-size:13px;opacity:.85}
.cta{display:inline-flex;align-items:center;gap:6px;margin-top:10px;padding:8px 14px;border-radius:999px;
background:#fff;color:#1638B8;font-weight:700;font-size:13px}.cta svg{width:16px;height:16px}
.private .cta{color:#4A23A8}
section{margin-top:22px}h2{display:flex;align-items:center;gap:8px;margin:0 0 12px;font-size:17px}
h2 svg{width:20px;height:20px;color:var(--flame,#FF9A3D)}
.grid{display:grid;grid-template-columns:repeat(5,1fr);gap:7px}
.tile{display:flex;flex-direction:column;align-items:center;gap:7px;min-width:0;padding:11px 2px 9px;
border-radius:18px;background:var(--card);border:1px solid var(--line)}.tile:active{background:var(--card2)}
.tile i{width:40px;height:40px;border-radius:12px;display:grid;place-items:center;font-style:normal;
box-shadow:0 4px 12px rgba(0,0,0,.25)}.tile i b{font:800 22px/1 system-ui,Roboto,sans-serif}
.tile i b.g{font-weight:700}.tile i b.serif{font:400 24px/1 Georgia,"Times New Roman",serif}
.tile i svg{width:24px;height:24px}.tile i.mark{color:#fff;font-weight:800;font-size:18px}
.tile span{max-width:100%;padding:0 2px;font-size:11px;letter-spacing:-.01em;color:var(--text);opacity:.9;
overflow:hidden;
text-overflow:ellipsis;white-space:nowrap}
.tools{padding:14px 10px 10px;border-radius:22px;background:var(--card);border:1px solid var(--line)}
.tools h2{padding-left:6px}.tools h2 svg{color:var(--accent2)}.row{display:flex}
.row a{flex:1;min-width:0;display:flex;flex-direction:column;align-items:center;gap:6px;padding:8px 2px;
position:relative}.row a+a:before{content:"";position:absolute;left:0;top:14px;bottom:14px;width:1px;
background:var(--line)}.row a:active{background:var(--card2);border-radius:14px}
.row svg{width:24px;height:24px;color:var(--text)}.row span{font-size:11px;color:var(--muted);white-space:nowrap}
.foot{color:var(--muted);font-size:12px;text-align:center;margin-top:26px;padding:0 8px}"""
}
