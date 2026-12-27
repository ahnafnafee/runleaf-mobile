"""Turn the official OpenCode app into Runleaf Mobile.

Run once, from a clean copy of the `android` folder of github.com/anomalyco/opencode-mobile:

    python <this file>

Every difference between the two apps is made here, so a newer OpenCode release can be taken by
copying its `android` folder and running this again.
"""
import re
from pathlib import Path
root = Path('.')
rd = lambda p: Path(p).read_text(encoding='utf-8')
def wr(p, s): Path(p).write_text(s, encoding='utf-8', newline='\n')

# -- resources: only the text between tags, never names
def words(s):
    s = re.sub(r'opencode pair( --remote)?', 'runleaf pair', s)
    s = s.replace('opencode service get password', 'runleaf pair')
    return s.replace('OpenCode', 'Runleaf').replace('opencode', 'runleaf')
ENGLISH = {
 'app_pairing_invalid_code': 'That isn’t a Runleaf pairing code. Run runleaf pair on your computer, then scan the QR code or paste the link.',
 'app_pairing_loopback': 'That server only listens on localhost, so this %1$s can’t reach it. Run runleaf pair on your computer to connect from any network.',
 'app_server_form_hint_new': 'Paste the link `runleaf pair` prints to pair, or use the address, username and password it shows.',
 'server_error_pairing_expired': 'This pairing code was already used, or runleaf pair was closed. Each link pairs one phone. Run `runleaf pair` again for a new one.',
 'server_error_pairing_unsupported': 'Couldn’t pair because this server doesn’t support pairing links. Update Runleaf on your computer, or enter the server manually.',
 'settings_pairing_computer_hint': 'On your computer, run %1$s in a terminal.',
 'settings_resonance_link_problem': 'Enter the full pairing link that runleaf pair prints.',
 'settings_resonance_link_hint': 'Copy the link that `runleaf pair` prints on your computer.',
 'settings_resonance_link_placeholder': 'runleaf://pair?code=…',
 'settings_resonance_password_hint': '`runleaf pair` shows it on the server’s computer.',
 'settings_notifications_unsupported_footer': 'Notifications aren’t set up on this computer. Run runleaf pair there to see why.',
 'composer_model_empty_message': 'Sign in with runleaf login on your computer, then try again.',
}
STRING = re.compile(r'(<string name="([^"]+)"[^>]*>)(.*?)(</string>)', re.S)
for f in root.rglob('src/*/res/values*/strings*.xml'):
    if 'build' in f.parts: continue
    text = old = rd(f)
    english = f.parent.name == 'values'
    def one(m):
        if m[2] in ENGLISH:
            return m[1] + ENGLISH[m[2]] + m[4] if english else '\0'
        return m[1] + words(m[3]) + m[4]
    text = STRING.sub(one, text)
    text = re.sub(r'[ \t]*\0\n?', '', text)
    text = re.sub(r'(<item [^>]*>)(.*?)(</item>)', lambda m: m[1] + words(m[2]) + m[3], text, flags=re.S)
    if english: text = re.sub(r'\b([Aa])n (Runleaf|runleaf)', r'\1 \2', text)
    if text != old: wr(f, text)

# -- code: string literals only
# A model vendor, and a constant that notification encryption depends on.
KEEP = ('OpenCode Zen', 'OpenCode mobile notifications v2')
LITERAL = re.compile(r'"(?:[^"\\\n]|\\.)*"')
def literal(m):
    s = m[0]
    if any(k in s for k in KEEP): return s
    s = re.sub(r'\bOpenCode\b', 'Runleaf', s)
    s = re.sub(r'\b([Aa])n Runleaf', r'\1 Runleaf', s)
    s = re.sub(r'opencode pair( --remote)?', 'runleaf pair', s)
    s = re.sub(r'\bopencode(-ios)?://', 'runleaf://', s)
    return s
for f in root.rglob('*.kt'):
    if 'build' in f.parts or 'build-logic' in f.parts: continue
    if f.name == 'ProjectIconTests.kt': continue
    text = old = rd(f)
    text = re.sub(r'""".*?"""', literal, text, flags=re.S)
    lines = []
    for line in text.split('\n'):
        if not re.match(r'\s*(\*|//|/\*)', line) and 'import ' not in line[:8]:
            line = LITERAL.sub(literal, line)
            line = re.sub(r'(username = |username != |username: String = |isBlank\(\)\) |placeholder = |PLACEHOLDER = |URL_SCHEME = |scheme\?*\.lowercase\(\) == |scheme != |URI\()"opencode"', r'\1"runleaf"', line)
        lines.append(line)
    text = '\n'.join(lines)
    if text != old: wr(f, text)

def sub(p, *pairs):
    s = rd(p)
    for a, b in pairs:
        assert s.count(a) >= 1, (p, a)
        s = s.replace(a, b)
    wr(p, s)
S = 'server/src/main/kotlin/ai/opencode/server/'
F = 'feature/%s/src/main/kotlin/ai/opencode/feature/%s/'
sub(S + 'OpenCodePairingLink.kt', (' && scheme != "opencode-ios"', ''),
    ('(?i:https?|opencode(?:-ios)?)', '(?i:https?|runleaf)'), ('(?i)(?:https?|opencode(?:-ios)?)', '(?i)(?:https?|runleaf)'),
    # The web page belongs to the OpenCode project; Runleaf never prints it.
    ('parts.host?.lowercase() != "opencode.ai"', 'parts.host?.lowercase() != PAIR_PAGE_HOST'),
    ('        private val userInfo =', '        /** Runleaf has no pairing page, so no web address counts as one. */\n        const val PAIR_PAGE_HOST = "pair.runleaf.invalid"\n\n        private val userInfo ='))
sub(S + 'DeveloperModeUploads.kt', ('https://opencode-voice-logs.anomalyco.workers.dev', 'https://uploads.runleaf.invalid'),
    ('object DeveloperModeUploads {', '// Runleaf runs no log server. A reserved address keeps reports on the phone.\nobject DeveloperModeUploads {'))
# Each computer runs its own notification relay, behind the address and password the phone paired with.
sub(F % ('system', 'system') + 'notifications/SessionNotifications.kt',
    ('        /** The relay\'s origin (`NotifyRelayURL`). */\n        const val RELAY_URL = "https://opencode-notify-relay.anomalyco.workers.dev"\n',
     '''        /** The relay on [server]'s computer: the server's own HTTPS address. */
        fun relay(server: OpenCodeServer): HttpUrl? =
            server.candidateURLs.firstNotNullOfOrNull { address -> address.toHttpUrlOrNull()?.takeIf { it.isHttps } }
'''),
    ('        val environment = environment ?: return false\n', '        val environment = environment ?: return false\n        val relay = relay(server) ?: return false\n'),
    ('publicKey, RELAY_URL.toHttpUrlOrNull(), Instant.now()', 'publicKey, relay, Instant.now()'),
    ('mint(token, environment, ref) ?:', 'mint(server, relay, token, environment, ref) ?:'),
    ('environment != null && RELAY_URL.toHttpUrlOrNull()?.isHttps == true', 'environment != null'),
    ('url: String, relay: HttpUrl? = RELAY_URL.toHttpUrlOrNull()): Boolean', 'url: String, relay: HttpUrl?): Boolean'),
    ('internal fun mint(token: String,', 'internal fun mint(server: OpenCodeServer, relay: HttpUrl, token: String,'),
    ('            val relay = RELAY_URL.toHttpUrlOrNull() ?: return null\n            val body', '            val body'),
    ('Fails open within three seconds, never follows a', 'Fails open within ten seconds, never follows a'),
    ('sends nothing but the token, environment, and ref.', 'sends nothing but the server\'s sign-in, the token, environment, and ref.'),
    ('.callTimeout(3, TimeUnit.SECONDS)', '.callTimeout(10, TimeUnit.SECONDS)'),
    ('                .post(body.toRequestBody("application/json".toMediaType()))\n                .build()\n            return try',
     '                .post(body.toRequestBody("application/json".toMediaType()))\n                .also { server.authorize(it) }\n                .build()\n            return try'))
# Sessions made in Runleaf's terminal are named like rl-123-456.
sub(F % ('system', 'system') + 'notifications/NotificationCrypto.kt',
    ('return sessionID.startsWith("ses") &&', 'return (sessionID.startsWith("ses") || sessionID.startsWith("rl-")) &&'),
    ('it in 97..122 || it.toInt() == 95 }', 'it in 97..122 || it.toInt() == 95 || it.toInt() == 45 }'))
sub(F % ('system', 'system') + 'NotificationDestination.kt',
    ('sessionID.startsWith("ses") &&', '(sessionID.startsWith("ses") || sessionID.startsWith("rl-")) &&'),
    ("|| it == '_'", "|| it == '_' || it == '-'"))
sub(F % ('voice', 'voice') + 'VoiceProvider.kt', ('https://opencode.ai/download', 'https://github.com/ahnafnafee/runleaf'))
sub(F % ('voice', 'voice') + 'VoiceOpenLinkFeature.kt', ('"opencode", "opencode-ios",', '"runleaf",'))
sub(F % ('media', 'media') + 'mcpapp/McpApp.kt', ('put("name", "opencode")', 'put("name", "runleaf")'))
sub(F % ('composer', 'composer') + 'modelpicker/OnePickerChip.kt', ('?: "opencode"', '?: "anthropic"'))
# A Windows server's folders start with a drive.
sub(S + 'live/LiveFiles.kt', ('val file = if (relative.startsWith("/")) File(relative)',
    'val file = if (relative.startsWith("/") || AgentFileReference.isWindowsAbsolute(relative)) File(relative)'))
s = rd(S + 'live/LiveFiles.kt')
if 'import ai.opencode.server.model.AgentFileReference\n' not in s:
    wr(S + 'live/LiveFiles.kt', s.replace('import ai.opencode.server.model.', 'import ai.opencode.server.model.AgentFileReference\nimport ai.opencode.server.model.', 1))

# -- onboarding: Runleaf pairs from a terminal only
sub(S + 'model/Models.kt', ('"OpenCode Zen", "Runleaf"', '"OpenCode Zen", "OpenCode"'))

V = F % ('settings', 'settings') + 'onboarding/'
sub(V + 'ResonanceFeature.kt', ('val mode: Mode = Mode.desktop', 'val mode: Mode = Mode.cli'))
sub(V + 'ResonanceModel.kt', ('ResonanceFeature.Mode = ResonanceFeature.Mode.desktop', 'ResonanceFeature.Mode = ResonanceFeature.Mode.cli'))
sub(V + 'ResonanceView.kt', ('    ResonanceModePicker(mode, palette, layout.reduceMotion, onSelect = { send(ResonanceFeature.Action.ModeTapped(it)) })\n    Spacer(Modifier.height(15.dp))\n', '    Spacer(Modifier.height(8.dp))\n'))
s = rd(V + 'ResonanceView.kt')
a = s.index('/** Desktop or CLI: a two-segment control'); b = s.index('\n}\n', a) + 3
wr(V + 'ResonanceView.kt', s[:a] + s[b:].lstrip('\n'))

# -- the mark
sub(V + 'ResonanceFieldShaders.kt',
 (' * The OpenCode mark in units of mu (a 4×5 frame with a 2×3 opening and a 2×2 block seated in its\n * bottom)', ' * The Runleaf mark in units of mu (a leaf 5 across with a terminal prompt on it)'),
 ('    return length(max(d, float2(0.0))) + min(max(d.x, d.y), 0.0);\n}\n', '''    return length(max(d, float2(0.0))) + min(max(d.x, d.y), 0.0);
}

float leaf(float2 p, float s) {
    float d = sdBox(p, float2(s));
    float2 a = p - float2(0.5 * s);
    float2 b = -p - float2(0.5 * s);
    if (a.x < 0.0 && a.y < 0.0) d = max(d, length(a) - 1.5 * s);
    if (b.x < 0.0 && b.y < 0.0) d = max(d, length(b) - 1.5 * s);
    return d;
}

float stroke(float2 p, float2 a, float2 b, float w) {
    float2 pa = p - a;
    float2 ba = b - a;
    return length(pa - ba * clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0)) - w;
}
'''),
 ('''    float od = sdBox(q, float2(2.0 * uu, 2.5 * uu));
    float hd = sdBox(q, float2(uu, 1.5 * uu));
    float fd = max(od, -hd);
    float bd = sdBox(q - float2(0.0, 0.5 * uu), float2(uu));
''', '''    float s = 2.5 * uu;
    float od = leaf(q, s);
    float fd = od;
    float bd = min(stroke(q, float2(-0.36, -0.36) * s, float2(0.0) * s, 0.1 * s),
                   stroke(q, float2(0.0) * s, float2(-0.46, 0.46) * s, 0.1 * s));
    bd = min(bd, sdBox(q - float2(0.26, 0.46) * s, float2(0.24, 0.1) * s));
'''),
 ('''    float3 frame = mix(mix(float3(0.118, 0.118, 0.129), float3(0.067, 0.067, 0.075), ty),
                       mix(float3(0.972, 0.972, 0.98), float3(0.875, 0.875, 0.9), ty), dark);
    float hair = sat(0.5 - (q.y + 2.5 * uu - 0.5) * k);
    frame = mix(frame, mix(float3(0.30, 0.30, 0.33), float3(1.0), dark), hair);
    frame = mix(frame, mix(float3(0.26, 0.26, 0.28), float3(0.70, 0.70, 0.73), dark), wc * 0.6);

    float3 rest = mix(float3(0.80, 0.80, 0.81), float3(0.30, 0.30, 0.315), dark) * (1.0 + 0.05 * sin(breath));
    float3 silver = mix(float3(0.42, 0.42, 0.44), float3(0.72, 0.72, 0.75), dark);
''', '''    float3 frame = mix(float3(0.882, 1.0, 0.45), float3(0.80, 0.94, 0.36), ty);

    float3 rest = float3(0.067, 0.086, 0.075) * (1.0 + 0.05 * sin(breath));
    float3 silver = float3(0.36, 0.48, 0.18);
'''),
 ('    float3 lit = mix(float3(0.067, 0.067, 0.075), float3(1.0), dark);\n', '    float3 lit = float3(0.067, 0.086, 0.075);\n'),
 ('''    layer = over(layer, block, sat(0.5 - bd * k) * vis);
    layer = over(layer, frame, sat(0.5 - fd * k) * vis);
''', '''    layer = over(layer, frame, sat(0.5 - fd * k) * vis);
    layer = over(layer, block, sat(0.5 - bd * k) * vis);
'''))

# A leaf 196 across, as in the launcher icon, with the prompt cut out so one tint reads.
LEAF = 'M0,147A147,147 0 0,1 147,0H196V49A147,147 0 0,1 49,196H0Z'
PROMPT = 'M63,63L78,48L122,99L58,163L43,148L92,99ZM100,133H147V153H100Z'
sys_res = 'feature/system/src/main/res/drawable/'
wr(sys_res + 'ic_opencode_mark.xml', f'''<?xml version="1.0" encoding="utf-8"?>
<!-- The Runleaf leaf in one color, for notification icons and widgets that tint it. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="228"
    android:viewportHeight="228">
    <group android:translateX="16" android:translateY="16">
        <path android:fillColor="#FFFFFFFF" android:fillType="evenOdd" android:pathData="{LEAF}{PROMPT}" />
    </group>
</vector>
''')
GLYPHS = {'r': ['....', '####', '#...', '#...', '#...', '#...'], 'u': ['....', '#..#', '#..#', '#..#', '#..#', '####'],
          'n': ['....', '####', '#..#', '#..#', '#..#', '#..#'], 'l': ['#'] * 6,
          'e': ['....', '####', '#..#', '####', '#...', '####'], 'a': ['....', '####', '...#', '####', '#..#', '####'],
          'f': ['###', '#..', '###', '#..', '#..', '#..']}
def pixels(word, x=0):
    out = ''
    for c in word:
        for y, row in enumerate(GLYPHS[c]):
            for m in re.finditer('#+', row):
                n = len(m[0]); out += f'M{x + m.start()},{y}h{n}v1h-{n}z'
        x += len(GLYPHS[c][0]) + 1
    return out, x
run, at = pixels('run'); leaf, width = pixels('leaf', at)
def wordmark(path, first, second, scale=5):
    wr(path, f'''<?xml version="1.0" encoding="utf-8"?>
<!-- The Runleaf wordmark on a {width - 1} x 6 grid. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{(width - 1) * scale}dp"
    android:height="{6 * scale}dp"
    android:viewportWidth="{width - 1}"
    android:viewportHeight="6">
    <path android:fillColor="{first}" android:pathData="{run}" />
    <path android:fillColor="{second}" android:pathData="{leaf}" />
</vector>
''')
wordmark(sys_res + 'ic_opencode_wordmark.xml', '#73FFFFFF', '#FFFFFFFF')
app = 'app/src/main/res/'
for d in ('drawable-nodpi', 'drawable-night-nodpi'): Path(app + d + '/opencode_wordmark.png').unlink()
Path(app + 'drawable-night').mkdir(exist_ok=True)
wordmark(app + 'drawable/opencode_wordmark.xml', '#8A8A90', '#131010')
wordmark(app + 'drawable-night/opencode_wordmark.xml', '#77777D', '#FFFFFF')
icon = lambda body: f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="432"
    android:viewportHeight="432">
    <group android:translateX="118" android:translateY="118">
{body}
    </group>
</vector>
'''
wr(app + 'drawable/ic_launcher_foreground.xml', icon(f'''        <path android:fillColor="#E0FF6C" android:pathData="{LEAF}" />
        <path android:fillColor="#93BB46" android:pathData="M196,0L0,196L87,155Z" />
        <path android:fillColor="#111613" android:pathData="{PROMPT}" />'''))
wr(app + 'drawable/ic_launcher_monochrome.xml', icon(f'''        <path android:fillColor="#FFFFFFFF" android:fillType="evenOdd" android:pathData="{LEAF}{PROMPT}" />'''))
sub('core/src/main/kotlin/ai/opencode/core/ui/DesignSystemGallery.kt', ('Text("opencode",', 'Text("runleaf",'))

# -- What's New is OpenCode's release history, and debug builds have OpenCode's icon
s = rd(F % ('settings', 'settings') + 'SettingsView.kt')
a = s.index('            settingsSection(key = "whats-new")'); b = s.index('            settingsSection(', a + 1)
wr(F % ('settings', 'settings') + 'SettingsView.kt', s[:a] + s[b:])
for f in ('drawable-nodpi/ic_dev_launcher.png', 'mipmap-anydpi/ic_launcher.xml'): Path('app/src/debug/res/' + f).unlink()

# -- identity, version and signing
m = rd('app/src/main/AndroidManifest.xml')
a = m.index('            <!-- https://opencode.ai/pair'); b = m.index('</intent-filter>', a) + len('</intent-filter>\n'); m = m[:a] + m[b:]
a = m.index('            <intent-filter>', m.index('android:scheme="opencode" />')); b = m.index('</intent-filter>', a) + len('</intent-filter>\n')
assert 'opencode-ios' in m[a:b]; m = m[:a] + m[b:]
wr('app/src/main/AndroidManifest.xml', m.replace('opencode://', 'runleaf://').replace('android:scheme="opencode"', 'android:scheme="runleaf"'))
sub('app/build.gradle.kts', ('applicationId = "ai.opencode.mobilecode"', 'applicationId = "dev.runleaf.mobile"'),
 ('orNull?.toIntOrNull() ?: 1', 'orNull?.toIntOrNull() ?: 14'), ('"0.1.0" +', '"2.2.9" +'),
 ('    // The release bundle is built unsigned; android-release.yml signs it with the Play upload key.\n', '''    // The key lives outside the repo (mobile/signing). Without it a release build is unsigned.
    val uploadKey = providers.environmentVariable("ANDROID_UPLOAD_KEYSTORE_PATH").orNull
    if (uploadKey != null) {
        signingConfigs.create("upload") {
            storeFile = file(uploadKey)
            storePassword = providers.environmentVariable("ANDROID_UPLOAD_STORE_PASSWORD").get()
            keyAlias = providers.environmentVariable("ANDROID_UPLOAD_KEY_ALIAS").get()
            keyPassword = providers.environmentVariable("ANDROID_UPLOAD_KEY_PASSWORD").get()
        }
    }
'''),
 ('        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"\n', '''        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Google's settings for notifications (mobile/signing). Without them the app offers none.
        providers.environmentVariable("RUNLEAF_GOOGLE_SERVICES").orNull?.let { path ->
            val google = groovy.json.JsonSlurper().parse(file(path)) as Map<*, *>
            val project = google["project_info"] as Map<*, *>
            val client = (google["client"] as List<*>).first() as Map<*, *>
            val key = (client["api_key"] as List<*>).first() as Map<*, *>
            resValue("string", "google_app_id", (client["client_info"] as Map<*, *>)["mobilesdk_app_id"] as String)
            resValue("string", "gcm_defaultSenderId", project["project_number"] as String)
            resValue("string", "google_api_key", key["current_key"] as String)
            resValue("string", "project_id", project["project_id"] as String)
        }
'''),
 ('        buildConfig = true\n', '        buildConfig = true\n        resValues = true\n'),
 ('            isShrinkResources = true\n', '            isShrinkResources = true\n            signingConfig = signingConfigs.findByName("upload")\n'))

# -- Runleaf's own features
C = F % ('composer', 'composer')
X = F % ('session', 'session')
H = F % ('drawer', 'drawer')
CORE = 'core/src/main/kotlin/ai/opencode/core/sharing/'
# The session list starts grouped by project. Settings › Sessions still changes it.
sub(CORE + 'ExperimentalFeature.kt',
    ('/** One experimental feature\'s switch: `experimental-<rawValue>`, off by default. */', '/** One experimental feature\'s switch: `experimental-<rawValue>`. Only Session List Options starts on. */'),
    ('SharedKey.appStorage("experimental-${feature.rawValue}", false)', 'SharedKey.appStorage("experimental-${feature.rawValue}", feature == ExperimentalFeature.sessionList)'))
sub(CORE + 'SharedKeys.kt', ('"session-list-shows-open", true', '"session-list-shows-open", false'),
    ('"session-list-grouping", SessionListGrouping.None', '"session-list-grouping", SessionListGrouping.Project'))

# The Inbox Sidebar experiment replaces the session list, so it follows Group By as well.
sub(H + 'InboxSidebarFeature.kt',
 ("    val updatedAt: Instant,\n) {\n    sealed interface Line {", "    val updatedAt: Instant,\n    /** The project the row is listed under while the list groups by project. */\n    val group: OpenCodeProject? = null,\n) {\n    sealed interface Line {"),
 ("        val project = OpenCodeProject.resolved(session, projects).name\n        InboxSidebarRow(\n            id = session.id,\n            title = session.title,\n            project = project.ifEmpty { null },\n            line = line,\n            unread = status.isUnread(session) && !status.isMuted(session.id),\n            updatedAt = session.updatedAt,\n",
  "        val project = OpenCodeProject.resolved(session, projects)\n        InboxSidebarRow(\n            id = session.id,\n            title = session.title,\n            project = project.name.ifEmpty { null },\n            line = line,\n            unread = status.isUnread(session) && !status.isMuted(session.id),\n            updatedAt = session.updatedAt,\n            group = project,\n"),
 ("/** Every listed session except archived ones:", """/** The rows under their projects. The project of the first row, which matters most, leads. */
internal fun List<InboxSidebarRow>.byProject(): List<Pair<OpenCodeProject, List<InboxSidebarRow>>> =
    filter { it.group != null }.groupBy { it.group!!.id }.values.map { it.first().group!! to it }

/** Every listed session except archived ones:"""))
sub(H + 'list/InboxSidebarList.kt',
    ('import ai.opencode.core.experiments.key\n',
     """import ai.opencode.core.experiments.key
import ai.opencode.core.sharing.SessionListGrouping
import ai.opencode.core.sharing.SharedKeys
"""),
    ('import ai.opencode.feature.drawer.R\n',
     """import ai.opencode.feature.drawer.R
import ai.opencode.feature.drawer.byProject
"""),
    ('import ai.opencode.feature.drawer.style.DrawerHeaderScrollState\n',
     """import ai.opencode.feature.drawer.style.DrawerHeaderScrollState
import ai.opencode.feature.drawer.style.DrawerMetrics
"""),
    ('import androidx.compose.foundation.lazy.LazyColumn\n',
     """import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
"""),
    ('import androidx.compose.runtime.rememberUpdatedState\n',
     """import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
"""),
    ('    openArchived: () -> Unit,\n',
     """    openArchived: () -> Unit,
    newSession: (directory: String) -> Unit,
"""),
    ("""            now = Instant.now()
        }
    }
""",
     """            now = Instant.now()
        }
    }
    val grouping by remember { shared(SharedKeys.sessionListGrouping).flow }.collectAsState()
    val searching by store.observe { it.search.isNotEmpty() }
    val serverID by store.observe { it.server.persistenceID }
    val collapsed by store.observe { it.collapsedDrawerProjects }
    var showingAll by rememberSaveable(serverID) { mutableStateOf(emptyList<String>()) }
"""),
    ("""    }
    val colors = OpenCodeTheme.colors
""",
     """    }
    val colors = OpenCodeTheme.colors
    val grouped = grouping == SessionListGrouping.Project && !searching
"""),
    ("""            items(rows, key = { it.id }) { row ->
                InboxSidebarSessionRow(
                    row = row,
""",
     """            val sessions: LazyListScope.(List<InboxSidebarRow>) -> Unit = { shown -> items(shown, key = { it.id }) { row ->
                InboxSidebarSessionRow(
                    row = row,
                    grouped = grouped,
"""),
    ("""                    held = { held(row.id) },
                )
""",
     """                    held = { held(row.id) },
                )
            } }
            if (!grouped) {
                sessions(rows)
            } else for ((project, listed) in rows.byProject()) {
                val hidden = (serverID to project.id) in collapsed
                item(key = "project-$serverID|${project.id}") {
                    DrawerListProjectHeaderCell(
                        project, serverLabel = null, isScope = false, collapsed = hidden,
                        onToggle = { store.send(HomeFeature.Action.DrawerProjectToggled(serverID, project.id)) },
                        onBack = {}, onNewSession = { newSession(project.directory) },
                    )
                }
                if (hidden) continue
                val shown = if (project.id in showingAll) listed else listed.take(DrawerListModel.projectGroupSize)
                sessions(shown.map { it.copy(project = null) })
                if (shown.size < listed.size) item(key = "show-all-$serverID|${project.id}") {
                    DrawerListShowAllRow(project, onClick = { showingAll = showingAll + project.id })
                }
"""),
    ('    held: () -> Unit,\n',
     """    held: () -> Unit,
    grouped: Boolean = false,
"""),
    ('            .background(openTint)\n',
     """            .background(openTint)
            .projectRail(if (grouped) projectGroupTint(row.group, colors.isDark) else null)
"""),
    ('        InboxSidebarRowView(row, now, checked)\n',
     '        InboxSidebarRowView(row, now, checked, grouped)\n'),
    ('internal fun InboxSidebarRowView(row: InboxSidebarRow, now: Instant, checked: Boolean?) {\n',
     'internal fun InboxSidebarRowView(row: InboxSidebarRow, now: Instant, checked: Boolean?, grouped: Boolean = false) {\n'),
    ('            .padding(horizontal = InboxSidebarMetrics.edge, vertical = 10.dp)\n',
     """            .padding(
                start = if (grouped) DrawerMetrics.leadingEdge else InboxSidebarMetrics.edge,
                end = InboxSidebarMetrics.edge, top = 10.dp, bottom = 10.dp,
            )
"""),
    ('        horizontalArrangement = Arrangement.spacedBy(8.dp),\n',
     '        horizontalArrangement = Arrangement.spacedBy(if (grouped) DrawerTunables.projectIconGap else 8.dp),\n'),
    ("""            restWidth = 8.dp,
            selectWidth = 18.dp,
""",
     """            restWidth = if (grouped) DrawerTunables.projectIconSize else 8.dp,
            selectWidth = if (grouped) DrawerTunables.projectIconSize else 18.dp,
"""),
    ('            Box(Modifier.size(8.dp).background(if (row.unread) colors.signal else Color.Transparent, CircleShape))\n',
     """            Box(Modifier.width(if (grouped) DrawerTunables.projectIconSize else 8.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(8.dp).background(if (row.unread) colors.signal else Color.Transparent, CircleShape))
            }
"""))
sub(H + 'HomeViewDrawer.kt', ("            openCatchUp = viewState::openCatchUp,\n            openArchived = openArchived,\n            modifier =", "            openCatchUp = viewState::openCatchUp,\n            openArchived = openArchived,\n            newSession = viewState::startNewSessionInProject,\n            modifier ="))

# Each project folds independently in both drawer layouts.
sub(H + 'HomeFeature.kt',
    ('        val drawerProjectServer: OpenCodeServer? = null,\n',
     """        val drawerProjectServer: OpenCodeServer? = null,
        val collapsedDrawerProjects: Set<Pair<String, String>> = emptySet(),
"""),
    ('        data class OpenSessionClosed(val sessionID: String, val server: OpenCodeServer) : Action\n',
     """        data class OpenSessionClosed(val sessionID: String, val server: OpenCodeServer) : Action
        data class DrawerProjectToggled(val serverID: String, val projectID: String) : Action
"""))
sub(H + 'HomeFeatureCore.kt',
    ('    is Action.OpenSessionClosed,\n',
     """    is Action.OpenSessionClosed,
    is Action.DrawerProjectToggled,
"""))
sub(H + 'HomeFeatureDrawer.kt',
    ("""            return Reduced(state.leavingCatchUp().openingDraft(directory = action.directory, reason = "you tapped a project's New Session"))
        }

""",
     """            return Reduced(state.leavingCatchUp().openingDraft(directory = action.directory, reason = "you tapped a project's New Session"))
        }

        is Action.DrawerProjectToggled -> {
            val key = action.serverID to action.projectID
            val collapsed = state.collapsedDrawerProjects
            return Reduced(state.copy(collapsedDrawerProjects = if (key in collapsed) collapsed - key else collapsed + key))
        }
"""))
sub(H + 'list/DrawerListModel.kt',
    ('    data class ProjectHeader(val projectID: String, val isScope: Boolean = false) : DrawerListItem\n',
     '    data class ProjectHeader(val projectID: String, val isScope: Boolean = false, val collapsed: Boolean = false) : DrawerListItem\n'),
    ('                        recentItems += DrawerListItem.ProjectHeader(groupID)\n',
     """                        val owner = projects.getValue(groupID)
                        val collapsed = (owner.server.persistenceID to owner.project.id) in state.collapsedDrawerProjects
                        recentItems += DrawerListItem.ProjectHeader(groupID, collapsed = collapsed)
                        if (collapsed) continue
"""),
    ('                val isEmpty = if (scope != null) history.isEmpty() else rows.isEmpty()\n',
     '                val isEmpty = history.isEmpty() && (scope != null || rows.isEmpty())\n'))
sub(H + 'list/DrawerListSessionCell.kt',
    ('projectGroupTint(row.project, colors.isDark).copy(alpha = 0.8f)', 'projectGroupTint(row.project, colors.isDark)'),
    ('import ai.opencode.core.ui.OpenCodeIcon\n',
     """import ai.opencode.core.ui.OpenCodeIcon
import ai.opencode.core.ui.OpenCodeMinTapTarget
"""),
    ("""    /** Session List Options: where a project's rail starts, from the list's edge, and its width. */
    val railStart: Dp = 27.dp
    val railWidth: Dp = 2.dp

    /** Session List Options: from the list's edge to a row under a project. */
    val groupedRowEdge: Dp = 35.dp
""",
     """    val railWidth: Dp = 1.dp
    val railStart: Dp get() = DrawerMetrics.leadingEdge + (DrawerTunables.projectIconSize - railWidth) / 2
    val groupedRowEdge: Dp get() = DrawerMetrics.rowEdge + DrawerTunables.projectIconSize + DrawerTunables.projectIconGap
    val actionInset: Dp get() = DrawerMetrics.rowEdge + DrawerMetrics.trailingInset + (indicatorSize - OpenCodeMinTapTarget) / 2
"""),
    ("""            .drawBehind {
                if (rail == null) return@drawBehind
                val railWidth = DrawerListSessionCell.railWidth.toPx()
                val railStart = DrawerListSessionCell.railStart.toPx()
                val railX = if (layoutDirection == LayoutDirection.Rtl) size.width - railStart - railWidth else railStart
                drawRect(
                    rail,
                    topLeft = Offset(railX, 0f),
                    size = Size(railWidth, size.height),
                )
            }
""",
     '            .projectRail(rail)\n'),
    ("                    // The check takes the project tile's place while the drawer selects.\n",
     """                    // The check takes the project tile's place while the drawer selects.
                    val tile = row.project.takeUnless { row.grouped }
"""),
    ('                        restWidth = if (row.project != null) side + DrawerTunables.projectIconGap else 0.dp,\n',
     '                        restWidth = if (tile != null) side + DrawerTunables.projectIconGap else 0.dp,\n'),
    ("""                        if (row.project != null) {
                            DrawerListProjectTile(
                                project = row.project,
""",
     """                        if (tile != null) {
                            DrawerListProjectTile(
                                project = tile,
"""))
sub(H + 'list/DrawerListSupportCells.kt',
    ('    return if (isDark) palette.border else palette.background',
     '    return (if (isDark) palette.border else palette.background).copy(alpha = if (isDark) 0.32f else 0.22f)'),
    ('projectGroupTint(project, colors.isDark).copy(alpha = 0.8f)', 'projectGroupTint(project, colors.isDark)'),
    ("""import ai.opencode.core.ui.OpenCodeIconSize
import ai.opencode.core.ui.OpenCodeMinTapTarget
import ai.opencode.core.ui.OpenCodeRadius
""",
     'import ai.opencode.core.ui.OpenCodeMinTapTarget\nimport ai.opencode.core.ui.OpenCodeRadius\n'),
    ('import androidx.compose.foundation.border\n',
     ''),
    ('import androidx.compose.ui.semantics.clearAndSetSemantics\n',
     """import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
"""),
    ('import androidx.compose.ui.unit.IntSize\n',
     """import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
"""),
    ("/** Session List Options: the tint a project's chip and rail take from its colour. */\n",
     ''),
    ("""/**
 * Session List Options: a project's name on its tint over the project's sessions, with + for a new
 * session in it. Over a list of the one project ([isScope]), back leads it.
 */
""",
     """internal fun Modifier.projectRail(tint: Color?): Modifier = if (tint == null) this else drawBehind {
    val width = DrawerListSessionCell.railWidth.toPx()
    val start = DrawerListSessionCell.railStart.toPx()
    val x = if (layoutDirection == LayoutDirection.Rtl) size.width - start - width else start
    drawRect(tint, topLeft = Offset(x, 0f), size = Size(width, size.height))
}

"""),
    ("""    onBack: () -> Unit,
    /** Null for another server's project, which has no + here. */
""",
     """    collapsed: Boolean,
    onToggle: () -> Unit,
    onBack: () -> Unit,
"""),
    ('    val tint = projectGroupTint(project, colors.isDark)\n',
     ''),
    ("""            .padding(top = if (isScope) 14.dp else 4.dp)
            .padding(start = if (isScope) DrawerMetrics.rowEdge - 4.dp else DrawerMetrics.leadingEdge, end = DrawerMetrics.rowEdge - 6.dp)
            .heightIn(min = OpenCodeMinTapTarget)
            .testTag("drawer-project-${project.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isScope) {
            OpenCodeIconButton(
                SFSymbol.ChevronLeft,
                contentDescription = stringResource(R.string.drawer_all_projects),
                onClick = onBack,
                style = OpenCodeIconButtonStyle.Standard,
                iconSize = 20.dp,
            )
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                project.name,
                style = OpenCodeTextStyles.footnote.copy(fontWeight = FontWeight.SemiBold),
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .background(tint.copy(alpha = 0.22f), RoundedCornerShape(OpenCodeRadius.sm))
                    .border(1.dp, tint.copy(alpha = 0.8f), RoundedCornerShape(OpenCodeRadius.sm))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
                    .semantics { heading() },
            )
            if (serverLabel != null) DrawerListServerLabel(serverLabel, Modifier.padding(start = 8.dp, end = 12.dp))
""",
     """            .padding(top = if (isScope) 14.dp else 8.dp, end = DrawerListSessionCell.actionInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val disclosure = if (isScope) Modifier else Modifier
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics {
                heading()
                if (collapsed) expand { onToggle(); true } else collapse { onToggle(); true }
            }
        Row(
            Modifier.weight(1f)
                .testTag("drawer-project-${project.id}")
                .then(disclosure)
                .heightIn(min = OpenCodeMinTapTarget)
                .padding(start = if (isScope) 0.dp else DrawerMetrics.leadingEdge, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isScope) {
                OpenCodeIconButton(
                    SFSymbol.ChevronLeft,
                    contentDescription = stringResource(R.string.drawer_all_projects),
                    onClick = onBack,
                    style = OpenCodeIconButtonStyle.Standard,
                    iconSize = DrawerTunables.projectIconSize,
                )
            } else {
                OpenCodeIcon(
                    if (collapsed) SFSymbol.ChevronRight else SFSymbol.ChevronDown,
                    contentDescription = null,
                    size = DrawerTunables.projectIconSize,
                    tint = colors.secondaryText,
                )
            }
            Text(
                project.name,
                style = OpenCodeTextStyles.callout.copy(fontWeight = FontWeight.SemiBold),
                color = colors.strongText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(start = if (isScope) 0.dp else DrawerTunables.projectIconGap)
                    .then(if (isScope) Modifier.semantics { heading() } else Modifier),
            )
            if (serverLabel != null) {
                Row(
                    Modifier
                        .padding(start = 8.dp)
                        .widthIn(max = 108.dp)
                        .background(colors.text.copy(alpha = if (colors.isDark) 0.10f else 0.06f), RoundedCornerShape(OpenCodeRadius.sm))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    OpenCodeIcon(SFSymbol.Desktopcomputer, contentDescription = null, size = 14.dp, tint = colors.secondaryText)
                    Text(
                        serverLabel,
                        style = OpenCodeTextStyles.caption1.copy(fontWeight = FontWeight.Medium),
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
"""),
    ("""            .drawBehind {
                drawRect(
                    rail,
                    topLeft = Offset(DrawerListSessionCell.railStart.toPx(), 0f),
                    size = Size(DrawerListSessionCell.railWidth.toPx(), size.height),
                )
            }
""",
     '            .projectRail(rail)\n'),
    ('        OpenCodeIcon(SFSymbol.ChevronRight, contentDescription = null, size = OpenCodeIconSize.small, tint = colors.tertiaryText)\n',
     '        OpenCodeIcon(SFSymbol.ChevronRight, contentDescription = null, size = DrawerListSessionCell.indicatorSize, tint = colors.tertiaryText)\n'))
sub(H + 'list/DrawerListView.kt',
    ('                            isScope = item.isScope,\n',
     """                            isScope = item.isScope,
                            collapsed = item.collapsed,
                            onToggle = { store.send(HomeFeature.Action.DrawerProjectToggled(group.server.persistenceID, group.project.id)) },
"""))

# Commands can list what may follow them, and the app answers a few itself.
sub(S + 'model/Composer.kt',
    ('import kotlinx.serialization.json.JsonObject\n', """import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.JsonObject
"""),
    ('data class OpenCodeAutocompleteCommand(val name: String, val description: String? = null) {\n    val id: String get() = name\n',
 """/** A choice description from `GET /api/command`: a string, but older servers send bools or numbers. */
object ChoiceDescriptionSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("ChoiceDescription", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: String?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value)
    }

    override fun deserialize(decoder: Decoder): String? {
        val element = (decoder as? JsonDecoder)?.decodeJsonElement()
            ?: return decoder.decodeString()
        return (element as? JsonPrimitive)?.contentOrNull
    }
}

data class OpenCodeAutocompleteCommand(
    val name: String,
    val description: String? = null,
    /** What may follow the command, suggested once it is typed or picked. */
    val choices: List<Choice> = emptyList(),
) {
    @Serializable
    data class Choice(val name: String, @Serializable(with = ChoiceDescriptionSerializer::class) val description: String? = null)

    val id: String get() = name
"""))
sub(C + 'AutocompleteModels.kt',
 ("""/** The app's own `/btw`, `/connect` and `/compact`, then the server's commands. */
""", """/** Commands the app answers itself, without the server. */
enum class AppCommand(val word: String, @StringRes val description: Int, val takesCount: Boolean = false) {
    New("new", R.string.composer_autocomplete_new),
    Resume("resume", R.string.composer_autocomplete_resume),
    Settings("settings", R.string.composer_autocomplete_settings),
    Rewind("rewind", R.string.composer_autocomplete_rewind, takesCount = true),
    ;

    companion object {
        /** The command [text] is, with its number (1 when it names none). */
        fun of(text: String): Pair<AppCommand, Int>? {
            val words = text.trim().split(Regex("\\\\s+"))
            val command = entries.firstOrNull { "/${it.word}".equals(words[0], ignoreCase = true) } ?: return null
            if (words.size == 1) return command to 1
            val count = words[1].toIntOrNull()
            return if (command.takesCount && words.size == 2 && count != null && count > 0) command to count else null
        }
    }
}

/** `/model gp`: the choices that fit what follows a command, each as the whole command. */
fun List<OpenCodeAutocompleteCommand>.choiceItems(body: String): List<AutocompleteItem> {
    val space = body.indexOfFirst { it == ' ' || it == '\\t' }
    if (space < 0) return emptyList()
    val command = firstOrNull { it.choices.isNotEmpty() && it.name.removePrefix("/").equals(body.substring(0, space), ignoreCase = true) } ?: return emptyList()
    if ('\\n' in body || '\\r' in body) return emptyList()
    val typed = body.substring(space + 1).trimStart()
    return command.choices
        .filter { typed.isEmpty() || AutocompleteFuzzy.score(it.name, typed) != null || it.description.orEmpty().contains(typed, ignoreCase = true) }
        .sortedByDescending { it.name.startsWith(typed, ignoreCase = true) }
        .map { AutocompleteItem.command(OpenCodeAutocompleteCommand("${command.name} ${it.name}", it.description)) }
}

/** The app's own commands and `/compact`, then the server's. */
"""),
 ("""    listOf(
        OpenCodeAutocompleteCommand(sideQuestionCommand, localized(R.string.composer_autocomplete_btw)),
        OpenCodeAutocompleteCommand(connectCommand, localized(R.string.composer_autocomplete_connect)),
        firstOrNull""", """    // Runleaf has no side questions, and accounts are signed in on the computer, so `/btw` and `/connect` stay unlisted.
    AppCommand.entries.map { app ->
        val choices = firstOrNull { it.name.removePrefix("/").equals(app.word, ignoreCase = true) }?.choices.orEmpty()
        OpenCodeAutocompleteCommand(app.word, localized(app.description), choices)
    } + listOf(
        firstOrNull"""),
 ('import java.io.File\n', 'import androidx.annotation.StringRes\nimport java.io.File\n'),
 ("""            openMentionKey: String? = null,
        ): AutocompleteTrigger? {""", """            openMentionKey: String? = null,
            commands: List<OpenCodeAutocompleteCommand> = emptyList(),
            awaitingCommands: Boolean = false,
        ): AutocompleteTrigger? {"""),
 ("""                    return AutocompleteTrigger(Mode.Command, body, "slash:0", 0, limit)
                }
""", """                    return AutocompleteTrigger(Mode.Command, body, "slash:0", 0, limit)
                }
                if (commands.choiceItems(body).isNotEmpty() ||
                    (awaitingCommands && body.indexOfFirst { it == ' ' || it == '\\t' } > 0 && '\\n' !in body && '\\r' !in body)) return AutocompleteTrigger(Mode.Command, body, "slash:1", 0, limit)
"""),
 ("""        val pool: List<AutocompleteItem> = when (mode) {""", """        if (mode == AutocompleteTrigger.Mode.Command) {
            if (query.any { it.isWhitespace() }) return commands.choiceItems(query)
            if (query.isNotEmpty()) {
                val choices = commands.choiceItems("$query ")
                if (choices.isNotEmpty()) return choices
            }
        }
        val pool: List<AutocompleteItem> = when (mode) {"""),
 ("""            // Still loading: the list opens once, with every command.
            AutocompleteTrigger.Mode.Command -> (if (commands.isEmpty()) commands else commands.withAppCommands()).map(AutocompleteItem::command)""", """            AutocompleteTrigger.Mode.Command -> commands.withAppCommands().distinctBy { it.name.removePrefix("/").lowercase() }.map(AutocompleteItem::command)"""),
 ("            pool.take(limit)\n", "            // Commands scroll: a bare `/` is how people find out what there is.\n            if (mode == AutocompleteTrigger.Mode.Command) pool else pool.take(limit)\n"),
)
sub(C + 'AutocompleteFeature.kt',
 ("            openMentionKey = openMention,\n", "            openMentionKey = openMention,\n            commands = state.commands,\n            awaitingCommands = state.loadedCommandsDirectoryKey != directoryKey(host.effectiveDirectory),\n"),
 ("chooseRow(targetID, state, draft, env)", "chooseRow(targetID, state, host, env)"),
 ("""        autocomplete: ComposerAutocompleteState,
        draft: String,
        env: ComposerAutocompleteEnvironment<A>,
    ): ComposerAutocompleteOutcome<A> {
        val trigger""", """        autocomplete: ComposerAutocompleteState,
        host: ComposerAutocompleteHost,
        env: ComposerAutocompleteEnvironment<A>,
    ): ComposerAutocompleteOutcome<A> {
        val draft = host.draft
        val trigger"""),
 ("""        val chip = ComposerAutocompleteChip(item = item, id = env.uuid.next())
""", """        val command = (item.payload as? AutocompleteItem.Payload.Command)?.command
        if (command != null && command.choices.isNotEmpty()) {
            // The command alone does little: its choices come next, in the same list.
            val typed = "${item.title} "
            val completed = typed + draft.substring(end).trimStart()
            env.haptics.play(Haptic.tap)
            return draftChanged(autocomplete.setCaret(typed.length, completed.length), host.copy(draft = completed), env, isCaretUpdate = true)
        }

        val chip = ComposerAutocompleteChip(item = item, id = env.uuid.next())
"""),
 ("if (item.kind == AutocompleteItem.Kind.Command && ComposerAutocompleteTunables.commandAction == AutocompleteCommandAction.Run) {",
  "val runsAtOnce = ComposerAutocompleteTunables.commandAction == AutocompleteCommandAction.Run || AppCommand.entries.any { it.word == command?.name && !it.takesCount }\n        if (item.kind == AutocompleteItem.Kind.Command && runsAtOnce) {"),
)
sub('feature/composer/src/main/res/values/strings.xml', ('    <string name="composer_autocomplete_connect">', """    <string name="composer_autocomplete_new">Start a session</string>
    <string name="composer_autocomplete_resume">Browse sessions</string>
    <string name="composer_autocomplete_settings">Open Settings</string>
    <string name="composer_autocomplete_rewind">Take back your last message and edit it</string>
    <string name="composer_autocomplete_connect">"""))
sub(X + 'SessionFeature.kt', ('        data object OpenConnections : Delegate\n', """        data object OpenConnections : Delegate
        /** The composer's `/resume`: Home shows the session list. */
        data object OpenSessions : Delegate
        /** The composer's `/settings`. */
        data object OpenSettings : Delegate
"""))
sub(X + 'SessionFeatureSend.kt',
 ('import ai.opencode.feature.composer.RequestDockFeature\n', 'import ai.opencode.feature.composer.AppCommand\nimport ai.opencode.feature.composer.RequestDockFeature\n'),
 ('    if (isConnectText(next.draft)) {\n', """    AppCommand.of(next.draft)?.let { (command, count) ->
        next = forgetSharedSend(next).withSendAfterUploads(null).withDictationError(null)
        val run = when (command) {
            AppCommand.New -> Action.Delegate(SessionFeature.Delegate.OpenDraft(next.effectiveDirectory))
            AppCommand.Resume -> Action.Delegate(SessionFeature.Delegate.OpenSessions)
            AppCommand.Settings -> Action.Delegate(SessionFeature.Delegate.OpenSettings)
            AppCommand.Rewind -> next.takeIf { !it.isRunning }?.promptBack(count)?.let(Action::RevertToHereTapped)
        }
        if (run == null) {
            haptics.play(Haptic.error)
            return Reduced(next)
        }
        next = next.copy(autocomplete = next.autocomplete.clearForSend()).withDraft("")
        if (!isDeferred && command != AppCommand.Rewind) haptics.play(Haptic.tap)
        var stopDictating: Effect<Action> = Effect.none()
        if (!keepsDictation) {
            val stopped = stopDictation(next)
            next = stopped.state
            stopDictating = stopped.effect
        }
        return Reduced(next, Effect.merge(stopDictating, Effect.send(run)))
    }
    if (isConnectText(next.draft)) {
"""),
)
sub(X + 'RunErrorState.kt', ('/** A new prompt, plain or command, ends any staged revert', """/** `/rewind`: the reader's message [count] back, leaving out commands the server answered without the model. */
internal fun State.promptBack(count: Int): String? {
    val boundary = session?.revertMessageID
    val end = boundary?.let { id -> items.indexOfFirst { startsMessage(it, id) } }?.takeIf { it >= 0 } ?: items.size
    val answered = autocomplete.commands.map { "/${it.name}" }.toSet()
    return items.subList(0, end)
        .filterNot { item ->
            item is OpenCodeTranscriptItem.UserText && item.text.substringBefore(' ') in answered && !swarmAssignment.containsMatchIn(item.text)
        }
        .mapNotNull(TranscriptEntry::promptID).distinct().let { it.getOrNull(it.size - count) }
}

private val swarmAssignment = Regex("^/swarm (run|review|retry) ")

/** A new prompt, plain or command, ends any staged revert"""))
sub(H + 'HomeFeature.kt', ('        val drawerCloseRequests: Int = 0,\n', '        val drawerCloseRequests: Int = 0,\n        /** Counts `/resume`: each one opens the session list. */\n        val sessionListRequests: Int = 0,\n'))
sub(H + 'HomeFeatureSessions.kt', ('    SessionFeature.Delegate.ReportProblem -> {\n', """    SessionFeature.Delegate.OpenSessions -> Reduced(state.copy(sessionListRequests = state.sessionListRequests + 1))
    SessionFeature.Delegate.OpenSettings -> Reduced(state, Effect.send(Action.SettingsTapped))
    SessionFeature.Delegate.ReportProblem -> {
"""))
sub(H + 'HomeView.kt', ('    // A computer just paired: open its sessions as the drawer button does.\n', """    val sessionListRequests by store.observe { it.sessionListRequests }
    val seenListRequests = remember { mutableStateOf(sessionListRequests) }
    LaunchedEffect(sessionListRequests) {
        if (seenListRequests.value == sessionListRequests) return@LaunchedEffect
        seenListRequests.value = sessionListRequests
        if (!view.usesSidebar) {
            view.isSessionDrawerPresented = true
        } else if (!store.state.isSidebarShown) {
            store.send(HomeFeature.Action.Settings(HomeSettingsFeature.Action.SidebarToggled))
        }
    }
    // A computer just paired: open its sessions as the drawer button does.
"""))

# Launchers crop the icon to a circle, so the leaf keeps clear of the edge.
for name in ('foreground', 'monochrome'):
    sub(app + f'drawable/ic_launcher_{name}.xml', ('<group android:translateX="118" android:translateY="118">',
        '<group android:translateX="118" android:translateY="118" android:pivotX="98" android:pivotY="98" android:scaleX="0.8" android:scaleY="0.8">'))

# -- tests of what changed above
T = '%s/src/test/kotlin/ai/opencode/%s/'
sub(T % ('server', 'server') + 'AppFeatureTests.kt', ('assertEquals("opencode-ios", URI(roundTrip)', 'assertEquals("runleaf", URI(roundTrip)'),
    ('This pairing code expired or was already used. Pairing links work once and expire quickly—link previews in Messages or Slack can use them up. Get a new code from Settings › Pairing in Runleaf Desktop or run `runleaf pair`.', ENGLISH['server_error_pairing_expired']))
sub(T % ('server', 'server') + 'PairPageLinkTests.kt', ('opencode.ai', 'pair.runleaf.invalid'))
sub(T % ('server', 'server') + 'ServerLinkTests.kt', ('"username":"opencode","password":"1790000000.token"', '"username":"runleaf","password":"1790000000.token"'))
sub(T % ('app', 'app') + 'AppFeatureTests.kt', ('listOf("opencode")', 'listOf("runleaf")'), ('"opencode:secret"', '"runleaf:secret"'),
    ('That isn’t a Runleaf pairing code. Open Settings › Pairing in Runleaf Desktop or run runleaf pair, then scan the QR code or paste the link.', ENGLISH['app_pairing_invalid_code']))
sub(T % ('feature/settings', 'feature/settings') + 'onboarding/ResonanceFeatureTests.kt', (
    '''        store.send(Action.ModeTapped(Mode.cli)) { it.copy(mode = Mode.cli) }
        store.send(Action.ModeTapped(Mode.cli))
        store.send(Action.ModeTapped(Mode.desktop)) { it.copy(mode = Mode.desktop) }
''', '''        store.send(Action.ModeTapped(Mode.desktop)) { it.copy(mode = Mode.desktop) }
        store.send(Action.ModeTapped(Mode.desktop))
        store.send(Action.ModeTapped(Mode.cli)) { it.copy(mode = Mode.cli) }
'''))
for f in root.glob('feature/transcript/src/test/**/CodeUrlAutolinkTests.kt'):
    sub(f, ('"https://opencode.ai/pair"', '"https://pair.runleaf.invalid/pair"'))
sub(T % ('feature/voice', 'feature/voice') + 'VoiceOpenLinkTests.kt', ('"shortcuts", "opencode",', '"shortcuts", "runleaf",'))
for f, line in (('composer', '        assertEquals("command:btw", store.state.autocomplete.selectedRowID)\n'),
                ('session', '        assertEquals("command:btw", store.state.autocomplete.selectedRowID)\n')):
    path = T % (f'feature/{f}', f'feature/{f}') + 'ComposerAutocompleteTests.kt'
    s = rd(path)
    a = s.index(line); b = s.index('// Dismiss via Escape', a)
    wr(path, s[:a] + s[a:b].replace('command:btw', 'command:new').replace('command:connect', 'command:resume') + s[b:])
sub(T % ('feature/session', 'feature/session') + 'ComposerAutocompleteTestsTextEdits.kt',
    ('        assertEquals(listOf("command:connect"), store.state.autocomplete.rows.map { it.id })\n\n        store.send(Action.Autocomplete(ComposerAutocompleteAction.RowChosen("command:connect"))) {\n            it.withDraft("").copy(autocomplete = it.autocomplete.closePopover(dismissed = false))\n        }\n        store.receive(Action.Delegate(SessionFeature.Delegate.OpenConnections))\n        store.finish()\n        assertEquals(listOf(Haptic.tap), haptics.log)\n',
     '        assertTrue("Runleaf does not list /connect", store.state.autocomplete.rows.none { it.id == "command:connect" })\n        store.finish()\n'),
    ('builtInConnectAppearsInSlashPickerAndOpensConnectionsWithoutSending', 'connectIsNotListed'),
    ('bareSlashIncludesConnectEvenWithMoreThanEightServerCommands', 'bareSlashListsEveryCommand'),
    ('        assertEquals(8, rows.size)\n        assertTrue(rows.any { it.id == "command:connect" })\n',
     '        assertEquals(listOf("command:new", "command:resume", "command:settings", "command:rewind", "command:compact"), rows.take(5).map { it.id })\n        assertEquals(15, rows.size)\n'))
sub(T % ('core', 'core') + 'experiments/ExperimentalFeatureTests.kt',
    ('/** No experiment starts on: graduated features have no switch at all. */', '/** Only Session List Options starts on. */'),
    ('assertFalse("$feature starts off", ExperimentalFeatures.liveValue(feature))', 'assertEquals("$feature", feature == ExperimentalFeature.sessionList, ExperimentalFeatures.liveValue(feature))'))
sub(T % ('feature/drawer', 'feature/drawer') + 'HomeFeatureTestsDrawer.kt',
    ('    fun openedSessionsJoinOpenUntilClosed() = homeTest { h ->\n', '    fun openedSessionsJoinOpenUntilClosed() = homeTest { h ->\n        h.setShared(SharedKeys.sessionListShowsOpen, true)\n'))
s = rd(T % ('feature/settings', 'feature/settings') + 'AllExperimentsTests.kt')
s = s.replace('assertEquals("$feature", feature in before, shared.on(feature))', 'assertEquals("$feature", feature in before || feature == ExperimentalFeature.sessionList, shared.on(feature))')
a = s.index('fun launchLeavesSwitchesAloneWhileAllIsOff')
s = s[:a] + s[a:].replace('assertFalse("$feature", shared.on(feature))', 'assertEquals("$feature", feature == ExperimentalFeature.sessionList, shared.on(feature))')
wr(T % ('feature/settings', 'feature/settings') + 'AllExperimentsTests.kt', s)
wr(T % ('feature/composer', 'feature/composer') + 'RunleafCommandTests.kt', """package ai.opencode.feature.composer

import ai.opencode.server.model.OpenCodeAutocompleteCommand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RunleafCommandTests {
    private val commands = listOf(
        OpenCodeAutocompleteCommand("pwd", "Show the working folder"),
        OpenCodeAutocompleteCommand(
            "model", "Choose the model",
            listOf(OpenCodeAutocompleteCommand.Choice("claude-opus", "Opus"), OpenCodeAutocompleteCommand.Choice("gpt-5", "GPT-5")),
        ),
    )

    private fun rows(draft: String): List<String>? = AutocompleteTrigger.detect(draft, commands = commands)?.let { trigger ->
        AutocompleteFuzzy.displayRows(trigger.mode, trigger.query, emptyList(), emptyList(), emptyList(), commands).map { it.title }
    }

    @Test fun choicesFollowTheirCommand() {
        assertEquals(listOf("/model claude-opus", "/model gpt-5"), rows("/model "))
        assertEquals(listOf("/model gpt-5"), rows("/model gp"))
        assertEquals(listOf("/model claude-opus"), rows("/MODEL opus"))
        assertNull("Words that fit no choice are the command's text", rows("/model what is this"))
        assertNull(rows("/pwd "))
        assertNull(rows("/unknown "))
    }

    @Test fun aChosenChoiceIsSentWithItsCommand() {
        val item = commands.choiceItems("model gp").single()
        val sent = ComposerAutocompleteDraftResolution.resolve("/model gpt-5 ", chips = listOf(ComposerAutocompleteChip(item)))
        assertEquals("model gpt-5", (sent as ComposerAutocompleteDraftResolution.Command).execution.name)
    }

    @Test fun theAppRecognizesItsOwnCommands() {
        assertEquals(AppCommand.New to 1, AppCommand.of("/new "))
        assertEquals(AppCommand.Rewind to 1, AppCommand.of("/rewind"))
        assertEquals(AppCommand.Rewind to 3, AppCommand.of("/Rewind 3"))
        for (text in listOf("/new idea for the app", "/rewind 0", "/rewind the tape", "/newest", "new", "")) assertNull(text, AppCommand.of(text))
    }
}
""")
wr(T % ('server', 'server') + 'CommandCatalogDecodingTests.kt', '''
package ai.opencode.server

import ai.opencode.server.internal.WireJson
import ai.opencode.server.live.DataPayload
import ai.opencode.server.model.OpenCodeAutocompleteCommand
import kotlinx.serialization.builtins.ListSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The `/api/command` catalog the Python server sends, with first-argument choices. */
class CommandCatalogDecodingTests {
    private fun decode(json: String): List<OpenCodeAutocompleteCommand> =
        WireJson.decodeFromString(
            DataPayload.serializer(ListSerializer(OpenCodeAutocompleteCommand.serializer())),
            json,
        ).data

    @Test fun oldServerCatalogWithBooleanChoiceDescriptionsLoads() {
        val commands = decode(
            """{"data":[
                {"name":"cyber","description":"Red-team mode: cyber prompt and tools",
                 "choices":[{"name":"on","description":true},{"name":"off","description":false}]},
                {"name":"fast","description":"Toggle fast mode",
                 "choices":[{"name":"on","description":"Enable fast mode"},{"name":"off","description":"Use normal speed"}]},
                {"name":"config","description":"Change engine preferences",
                 "choices":[{"name":"caveman on","description":"Ask for terse replies"}]},
                {"name":"quota","description":"Show 5-hour and weekly quota per provider",
                 "choices":[{"name":"all","description":"Show every provider's quota"},{"name":"anthropic","description":"Show anthropic's quota"}]},
                {"name":"compact","description":"Condense earlier messages"}
            ]}""",
        )
        assertEquals(listOf("cyber", "fast", "config", "quota", "compact"), commands.map { it.name })
        val cyber = commands.single { it.name == "cyber" }
        assertEquals(listOf("on", "off"), cyber.choices.map { it.name })
        assertEquals("true", cyber.choices[0].description)
        assertEquals("false", cyber.choices[1].description)
        assertEquals("caveman on", commands.single { it.name == "config" }.choices.single().name)
        assertEquals("anthropic", commands.single { it.name == "quota" }.choices[1].name)
    }

    @Test fun newServerCatalogWithStringChoiceDescriptionsLoads() {
        val commands = decode(
            """{"data":[
                {"name":"cyber","description":"Red-team mode: cyber prompt and tools",
                 "choices":[{"name":"on","description":"Turn red-team mode on"},{"name":"off","description":"Turn red-team mode off"},{"name":"status","description":"Show red-team mode"}]},
                {"name":"compact","description":"Condense earlier messages"}
            ]}""",
        )
        assertEquals(listOf("cyber", "compact"), commands.map { it.name })
        val cyber = commands.single { it.name == "cyber" }
        assertEquals(listOf("on", "off", "status"), cyber.choices.map { it.name })
        assertEquals("Turn red-team mode on", cyber.choices[0].description)
        assertTrue(commands.single { it.name == "compact" }.choices.isEmpty())
    }
}
''')

sub(T % ('feature/drawer', 'feature/drawer') + 'InboxSidebarTests.kt', ('''        val rows = h.state { state() }.inboxSidebarRows()
''', '''        val rows = h.state { state() }.inboxSidebarRows()
        val groups = rows.byProject()
        assertEquals("grouping drops no session", rows.map { it.id }.toSet(), groups.flatMap { it.second }.map { it.id }.toSet())
        assertEquals("the first row's project leads", rows.first().id, groups.first().second.first().id)
        assertEquals(groups.size, groups.map { it.first.id }.toSet().size)
'''))
sub('docs/parity/drawer.md',
    ('(`DelegateAction.SessionOnServerTapped`). |',
     '(`DelegateAction.SessionOnServerTapped`). Runleaf keeps a collapsed project’s header visible and skips its rows and Show All. Open, Pinned, search and single-project lists keep their own visibility. |'),
    ('440b77f0 (a32edc20): the tile shows whenever the row has a project; the two-line subtitle is gon',
     '440b77f0 (a32edc20): the tile shows when the row has a project and is outside a grouped section; the two-line subtitle is gon'),
    ('(`drawer-load-more-retry`, the reducer plays `Haptic.tap`). |',
     '(`drawer-load-more-retry`, the reducer plays `Haptic.tap`). Runleaf adds a disclosure chevron with TalkBack expand and collapse actions. Project names, session titles and Show All share a text column beside a 1 dp guide. When several servers are listed, a compact computer label sits beside the project name. The plus button remains a separate target. |'),
    ('reply (`preservingInProgressText`). |',
     'reply (`preservingInProgressText`). Runleaf keeps disclosure state in Home by server and project ID for the lifetime of the window. |'),
    ('joins project, line, “Unread”, age. |',
     'joins project, line, “Unread”, age. Runleaf uses the same project disclosure controls and columns as the regular drawer while retaining inline Show All and reply previews. |'))
sub(T % ('feature/drawer', 'feature/drawer') + 'DrawerPerfGateTests.kt',
    ("""            sessionKeys(build(state.copy(drawerProject = alpha, drawerProjectServer = other, sessionPages = SessionPages(older = SessionPageCursor(next = "cursor"))), grouped)),
        )
    }

""",
     """            sessionKeys(build(state.copy(drawerProject = alpha, drawerProjectServer = other, sessionPages = SessionPages(older = SessionPageCursor(next = "cursor"))), grouped)),
        )
    }

    @Test fun projectDisclosureIsIndependentByHostAndDoesNotHideOpenOrScopedSessions() {
        val other = OpenCodeServer(url = "http://localhost:10", username = "", password = "")
        val alpha = OpenCodeProject(id = "pa", name = "Alpha", directory = "/a")
        val local = (1..5).map { session("a$it", updated = it.toLong(), project = "pa", directory = "/a") }
        val remote = session("r", updated = 9, project = "pa", directory = "/a")
        val snapshot = OpenCodeHomeSnapshot(listOf(alpha), listOf(remote), emptySet())
        val options = DrawerSessionListOptions(
            showsOpen = true, grouping = SessionListGrouping.Project,
            otherServers = listOf(DrawerOtherServer(other, snapshot)),
        )
        val state = home(local, listOf(alpha)).copy(openSessionKeys = keys("a1"))
        val feature = HomeFeature()
        val toggle = HomeFeature.Action.DrawerProjectToggled(server.persistenceID, alpha.id)
        val folded = feature.reduceDrawer(state, toggle).state
        val remoteHeader = "project-${other.persistenceID}|pa"
        assertEquals(
            listOf("header-Open", "session-a1", remoteHeader, "session-r", "project-pa"),
            sessionKeys(build(folded, options)),
        )
        val both = feature.reduceDrawer(folded, HomeFeature.Action.DrawerProjectToggled(other.persistenceID, alpha.id)).state
        assertEquals(listOf(remoteHeader, "project-pa"), sessionKeys(build(both.copy(openSessionKeys = emptyList()), options)))
        assertEquals(
            listOf("project-pa", "session-a5", "session-a4", "session-a3", "session-a2", "session-a1"),
            sessionKeys(build(both.copy(drawerProject = alpha), options)),
        )
        assertEquals(
            listOf("header-Open", "session-a1", remoteHeader, "project-pa", "session-a5", "session-a4", "session-a3", "show-all-pa"),
            sessionKeys(build(feature.reduceDrawer(both, toggle).state, options)),
        )
    }

"""))

# Keep sessions on the current server unless the user includes other computers.
sub(CORE + 'SharedKeys.kt',
    ("""    /** The saved servers (by `persistenceID`) whose sessions the drawer leaves out while another is in use. */
    val sessionListHiddenServerIDs = SharedKey.appStorage<Set<String>>("session-list-hidden-servers", emptySet())
""",
     """    /** Saved servers explicitly included alongside the connected server. */
    val sessionListIncludedServerIDs = SharedKey.appStorage<Set<String>>("session-list-included-servers", emptySet())
"""))
sub(H + 'HomeFeatureComposition.kt',
    ('            Reduced(state, Effect.run { delivered.removeAll(threads) })\n',
     '            Reduced(state, Effect.run { delivered.removeAll(state.server.persistenceID, threads) })\n'),
    ('            Reduced(state, Effect.run { delivered.removeNeedsInput(answered) })\n',
     '            Reduced(state, Effect.run { delivered.removeNeedsInput(state.server.persistenceID, answered) })\n'))
sub(H + 'HomeFeatureCore.kt',
    ('import ai.opencode.feature.settings.HomeSettingsFeature\n',
     """import ai.opencode.feature.settings.HomeSettingsFeature
import ai.opencode.feature.settings.SettingsFeature
"""),
    ("""    val readsOtherServers = action == Action.Task || action == Action.SceneBecameActive ||
        action is Action.SessionDrawerArrived && action.isOpen
""",
     """    val preference = when (action) {
        is Action.Settings -> action.action
        is Action.SettingsScreen -> {
            val presented = (action.action as? PresentationAction.Presented)?.action
            (presented as? SettingsFeature.Action.Settings)?.action
        }
        else -> null
    } as? HomeSettingsFeature.Action.SessionListServerShownChanged
    if (preference != null && !preference.on) {
        s = s.copy(otherServerReads = s.otherServerReads - preference.serverID)
        if (s.drawerProjectServer?.persistenceID == preference.serverID) {
            s = s.copy(drawerProject = null, drawerProjectServer = null)
        }
    }
    val readsOtherServers = action == Action.Task || action == Action.SceneBecameActive ||
        action is Action.SessionDrawerArrived && action.isOpen || preference?.on == true
"""),
    ("""    if (!dependency(ExperimentalFeatures)(ExperimentalFeature.sessionList)) return emptyList()
    val hidden = shared(SharedKeys.sessionListHiddenServerIDs).value
""",
     """    val included = shared(SharedKeys.sessionListIncludedServerIDs).value
    if (included.isEmpty()) return emptyList()
    val features = dependency(ExperimentalFeatures)
    if (!features(ExperimentalFeature.sessionList) || features(ExperimentalFeature.inboxSidebar)) return emptyList()
"""),
    ('        id != state.server.persistenceID && id !in hidden &&\n',
     '        id != state.server.persistenceID && id in included &&\n'))
sub(H + 'HomeFeatureDrawer.kt',
    ('import ai.opencode.core.sharing.ExperimentalFeature\n',
     """import ai.opencode.core.sharing.ExperimentalFeature
import ai.opencode.core.sharing.SharedKeys
"""),
    ('            if (!saved || id == state.server.persistenceID) return Reduced(state)\n',
     '            if (!saved || id == state.server.persistenceID || id !in shared(SharedKeys.sessionListIncludedServerIDs).value) return Reduced(state)\n'))
sub(H + 'HomeView.kt',
    ('    val previewRevision by store.observe { it.previewRevision }\n',
     """    val previewRevision by store.observe { it.previewRevision }
    val serverID by store.observe { it.server.persistenceID }
"""),
    ("""                HomeSessionStack(store, view, usesSidebar, onCatchUpOpen = {
                    controller.captureCardThen {
                        if (store.state.catchUp != null) store.send(HomeFeature.Action.catchUpOpenTapped)
                    }
                })
""",
     """                key(serverID) {
                    HomeSessionStack(store, view, usesSidebar, onCatchUpOpen = {
                        controller.captureCardThen {
                            if (store.state.catchUp != null) store.send(HomeFeature.Action.catchUpOpenTapped)
                        }
                    })
                }
"""),
    ('        if (previous == null || previous == serverID) return@LaunchedEffect\n',
     """        if (previous == null || previous == serverID) return@LaunchedEffect
        view.selection.clear()
        view.chosenSessionID = null
        view.showsArchived = false
"""))
sub(H + 'HomeViewDrawer.kt',
    ("""    val hiddenServerIDs by remember { shared(SharedKeys.sessionListHiddenServerIDs).flow }.collectAsState()
    val cachedSnapshots by remember { shared(ServerSharedKeys.cachedHomeSnapshots).flow }.collectAsState()
    val otherServers = remember(savedServers, hiddenServerIDs, cachedSnapshots, serverID) {
""",
     """    val includedServerIDs by remember { shared(SharedKeys.sessionListIncludedServerIDs).flow }.collectAsState()
    val cachedSnapshots by remember { shared(ServerSharedKeys.cachedHomeSnapshots).flow }.collectAsState()
    val otherServers = remember(savedServers, includedServerIDs, cachedSnapshots, serverID) {
"""),
    ('            if (id == serverID || id in hiddenServerIDs) continue\n',
     '            if (id == serverID || id !in includedServerIDs) continue\n'))
sub(H + 'list/DrawerListModel.kt',
    ('    enum class Unsent { Sending, Failed }\n',
     """    enum class Unsent { Sending, Failed }

    val rowID: String = if (remote) server.persistenceID + "|" + session.id else session.id
"""),
    ("""            val scope = if (options != null) state.drawerProject else null
            val scopeServer = state.drawerProjectServer
            val scopeID = if (scope != null && scopeServer != null) scopeServer.persistenceID + "|" + scope.id else scope?.id

            val others = options?.otherServers.orEmpty()
            val remoteRows = LinkedHashMap<String, DrawerListRow>()
            if (others.isNotEmpty()) {
                // A server saved twice lists its sessions once.
                val seen = state.sessions.mapTo(HashSet()) { it.id }
""",
     """            val others = options?.otherServers.orEmpty()
                .filterNot { it.server.persistenceID == state.server.persistenceID }
                .distinctBy { it.server.persistenceID }
            val scopeServer = state.drawerProjectServer
            val scope = state.drawerProject.takeIf {
                options != null && (scopeServer == null || others.any { it.server.persistenceID == scopeServer.persistenceID })
            }
            val scopeID = if (scope != null && scopeServer != null) scopeServer.persistenceID + "|" + scope.id else scope?.id

            val remoteRows = LinkedHashMap<String, DrawerListRow>()
            if (others.isNotEmpty()) {
"""),
    ("""                        if (!seen.add(session.id)) continue
                        remoteRows[prefix + session.id] = DrawerListRow(
""",
     """                        val key = prefix + session.id
                        if (key in remoteRows) continue
                        remoteRows[key] = DrawerListRow(
"""),
    ("""            fun serverLabel(server: OpenCodeServer): String? =
                if (others.isEmpty()) null else serverLabels.getOrPut(server.persistenceID) { server.friendlyName }
""",
     """            if (others.isNotEmpty()) {
                val servers = listOf(state.server) + others.map { it.server }
                for ((name, members) in servers.groupBy { it.friendlyName(among = servers) }) {
                    members.sortedBy { it.persistenceID }.forEachIndexed { index, server ->
                        serverLabels[server.persistenceID] = if (members.size == 1) name else "${index + 1} · $name"
                    }
                }
            }
            fun serverLabel(server: OpenCodeServer): String? =
                if (serverLabels.isEmpty()) null else serverLabels[server.persistenceID]
"""),
    ('                    rows[session.id] = row(session, pinned = true)\n',
     '                    rows[session.id] = row(session, pinned = true).copy(serverLabel = serverLabel(state.server))\n'),
    ('                    rows[remote.session.id] = remote.copy(isPinnedSection = true)\n',
     '                    rows[remote.rowID] = remote.copy(isPinnedSection = true, serverLabel = serverLabel(remote.server))\n'),
    ("""                    reducedMotion = inputs.reducedMotion,
                    increasedContrast = inputs.increasedContrast,
""",
     """                    reducedMotion = inputs.reducedMotion,
                    increasedContrast = inputs.increasedContrast,
                    serverLabel = if (scope == null && options?.grouping != SessionListGrouping.Project) serverLabel(state.server) else null,
"""),
    ("""                        val found = if (key.startsWith(prefix)) {
                            recentsByID[key.removePrefix(prefix)]?.let { row(it, pinned = false) }
                        } else {
                            remoteRows[key]
                        }
                        if (found == null || found.session.id in rows) continue
                        if (openItems.isEmpty()) openItems += header(DrawerSectionHeaderKind.Open, follows = true)
                        rows[found.session.id] = found.copy(closable = true)
                        openItems += DrawerListItem.Session(found.session.id)
""",
     """                        val found = remoteRows[key] ?: if (key.startsWith(prefix)) {
                            recentsByID[key.removePrefix(prefix)]?.let { row(it, pinned = false) }
                        } else null
                        if (found == null || found.rowID in rows) continue
                        if (openItems.isEmpty()) openItems += header(DrawerSectionHeaderKind.Open, follows = true)
                        rows[found.rowID] = found.copy(closable = true, serverLabel = serverLabel(found.server))
                        openItems += DrawerListItem.Session(found.rowID)
"""),
    ('                        if (remote.session.id !in rows) listed += remote.copy(serverLabel = if (labelled) serverLabel(remote.server) else null)\n',
     '                        if (remote.rowID !in rows) listed += remote.copy(serverLabel = if (labelled) serverLabel(remote.server) else null)\n'),
    ("""                    for (row in history) {
                        rows[row.session.id] = row
                        recentItems += DrawerListItem.Session(row.session.id)
""",
     """                    for (row in history) {
                        rows[row.rowID] = row
                        recentItems += DrawerListItem.Session(row.rowID)
"""),
    ("""                        rows[row.session.id] = row
                        recentItems += DrawerListItem.Session(row.session.id)
""",
     """                        rows[row.rowID] = row
                        recentItems += DrawerListItem.Session(row.rowID)
"""),
    ("""                            rows[row.session.id] = row.copy(grouped = true)
                            recentItems += DrawerListItem.Session(row.session.id)
""",
     """                            rows[row.rowID] = row.copy(grouped = true)
                            recentItems += DrawerListItem.Session(row.rowID)
"""))
sub(H + 'list/DrawerListSessionCell.kt',
    ("""    val hold = remember(row.session.id) { DrawerRowHoldState() }
    val currentActions by rememberUpdatedState(actions)
    val key = remember(row.session.id) { DrawerPinDrag.ItemKey.Row(row.session.id) }
    val rowCoordinates = remember(row.session.id) { arrayOfNulls<LayoutCoordinates>(1) }
""",
     """    val hold = remember(row.rowID) { DrawerRowHoldState() }
    val currentActions by rememberUpdatedState(actions)
    val key = remember(row.rowID) { DrawerPinDrag.ItemKey.Row(row.rowID) }
    val rowCoordinates = remember(row.rowID) { arrayOfNulls<LayoutCoordinates>(1) }
"""),
    ('    DisposableEffect(row.session.id) {\n',
     '    DisposableEffect(row.rowID) {\n'),
    ("""    val previousID = remember { arrayOf(row.session.id) }
    val animateStatus = previousID[0] == row.session.id
    previousID[0] = row.session.id
""",
     """    val previousID = remember { arrayOf(row.rowID) }
    val animateStatus = previousID[0] == row.rowID
    previousID[0] = row.rowID
"""),
    ('                        sessionID = row.session.id,\n',
     '                        sessionID = row.rowID,\n'))
sub(H + 'list/DrawerListView.kt',
    ('                        val rowActions = remember(row.session.id, row.unread, row.isPinnedSection, row.remote, row.server) {\n',
     '                        val rowActions = remember(row.rowID, row.unread, row.isPinnedSection, row.remote, row.server) {\n'),
    ('        pressed = { store.send(HomeFeature.Action.DrawerRowPressed(id)) },\n',
     '        pressed = { if (!row.remote) store.send(HomeFeature.Action.DrawerRowPressed(id)) },\n'),
    ('        dismantled = { if (pinDrag.activeSessionID == id) pinDrag.cancelDrag() },\n',
     '        dismantled = { if (pinDrag.activeSessionID == row.rowID) pinDrag.cancelDrag() },\n'))
sub(H + 'notices/InAppNotices.kt',
    ("""    val removeAll: suspend (sessionIDs: Set<String>) -> Unit,
    /** Only their needs-input notifications, once the request is answered. */
    val removeNeedsInput: suspend (sessionIDs: Set<String>) -> Unit,
""",
     """    val removeAll: suspend (serverKey: String, sessionIDs: Set<String>) -> Unit,
    /** Only their needs-input notifications, once the request is answered. */
    val removeNeedsInput: suspend (serverKey: String, sessionIDs: Set<String>) -> Unit,
"""),
    ("""                removeAll = { ids -> withContext(Dispatchers.Default) { SessionPushNotifications.remove(context, ids, needsInputOnly = false) } },
                removeNeedsInput = { ids -> withContext(Dispatchers.Default) { SessionPushNotifications.remove(context, ids, needsInputOnly = true) } },
""",
     """                removeAll = { serverKey, ids -> withContext(Dispatchers.Default) { SessionPushNotifications.remove(context, serverKey, ids, needsInputOnly = false) } },
                removeNeedsInput = { serverKey, ids -> withContext(Dispatchers.Default) { SessionPushNotifications.remove(context, serverKey, ids, needsInputOnly = true) } },
"""),
    ('        override val testValue = DeliveredNotificationsClient(removeAll = {}, removeNeedsInput = {}, removeStale = { _, _, _ -> })\n',
     '        override val testValue = DeliveredNotificationsClient(removeAll = { _, _ -> }, removeNeedsInput = { _, _ -> }, removeStale = { _, _, _ -> })\n'))
sub(X + 'SessionViewLifecycle.kt',
    ('import ai.opencode.feature.session.SessionFeature.State\n',
     """import ai.opencode.feature.session.SessionFeature.State
import ai.opencode.feature.system.NotificationDestination
"""),
    ("""    val sessionID by store.observe { it.session?.id }
    val isVisible by store.observe { it.isVisible }
    val isCovered by store.observe { it.isCovered }
    val latestSessionID by rememberUpdatedState(sessionID)
    LaunchedEffect(notifications, sceneActive, isVisible, isCovered, sessionID) {
        notifications.setVisibleSession(sceneActive && isVisible && !isCovered, sessionID)
    }
    DisposableEffect(notifications) {
        onDispose { if (!changingConfigurations()) notifications.setVisibleSession(false, latestSessionID) }
""",
     """    val destination by store.observe { state -> state.session?.let { NotificationDestination(state.server.persistenceID, it.id) } }
    val isVisible by store.observe { it.isVisible }
    val isCovered by store.observe { it.isCovered }
    val latestDestination by rememberUpdatedState(destination)
    LaunchedEffect(notifications, sceneActive, isVisible, isCovered, destination) {
        notifications.setVisibleSession(sceneActive && isVisible && !isCovered, destination)
    }
    DisposableEffect(notifications) {
        onDispose { if (!changingConfigurations()) notifications.setVisibleSession(false, latestDestination) }
"""))
sub(F % ('settings', 'settings') + 'HomeSettingsFeature.kt',
    ("""                val hidden = shared(SharedKeys.sessionListHiddenServerIDs).value
                setShared(SharedKeys.sessionListHiddenServerIDs, if (action.on) hidden - action.serverID else hidden + action.serverID)
""",
     """                if (action.serverID != state.server?.persistenceID) {
                    val included = shared(SharedKeys.sessionListIncludedServerIDs).value
                    setShared(SharedKeys.sessionListIncludedServerIDs, if (action.on) included + action.serverID else included - action.serverID)
                }
"""))
sub(F % ('settings', 'settings') + 'SessionsSettingsView.kt',
    ('    val hiddenServerIDs by remember { shared(SharedKeys.sessionListHiddenServerIDs).flow }.collectAsState()\n',
     """    val includedServerIDs by remember { shared(SharedKeys.sessionListIncludedServerIDs).flow }.collectAsState()
    val inboxSidebar by remember { shared(ExperimentalFeature.inboxSidebar.key).flow }.collectAsState()
"""),
    ("""            if (savedServers.size > 1) {
                settingsSection(key = "session-list-servers", header = serversHeader, footer = footerText(serversFooter)) {
""",
     """            if (savedServers.size > 1 && !ExperimentalFeature.inboxSidebar.isActive(inboxSidebar)) {
                val includesOthers = savedServers.any { it.persistenceID != currentServerID && it.persistenceID in includedServerIDs }
                settingsSection(key = "session-list-servers", header = serversHeader, footer = if (includesOthers) footerText(serversFooter) else null) {
"""),
    ('                            checked = id == currentServerID || id !in hiddenServerIDs,\n',
     '                            checked = id == currentServerID || id in includedServerIDs,\n'))
sub(F % ('system', 'system') + 'intents/SystemActionActivity.kt',
    ('                .setData(Uri.parse("opencode-system://push/$sessionID"))\n',
     '                .setData(Uri.parse("opencode-system://push/${Uri.encode(ref)}/${Uri.encode(sessionID)}"))\n'))
sub(F % ('system', 'system') + 'notifications/NotificationService.kt',
    ("""    fun remove(context: Context, sessionIDs: Set<String>, needsInputOnly: Boolean) {
        if (sessionIDs.isEmpty()) return
""",
     """    fun remove(context: Context, serverKey: String, sessionIDs: Set<String>, needsInputOnly: Boolean) {
        if (sessionIDs.isEmpty()) return
        val ref = SessionNotifications.shared.savedRef(serverKey) ?: return
"""),
    ('            if (extras.getString(EXTRA_SESSION) !in sessionIDs) continue\n',
     '            if (!matchesSession(ref, key, extras.getString(EXTRA_SESSION), sessionIDs)) continue\n'),
    ("""            keys.add(key)
        }
        PushNotifications.cancel(context, keys)
    }
""",
     """            keys.add(key)
        }
        PushNotifications.cancel(context, keys)
    }

    internal fun matchesSession(ref: String, tag: String, sessionID: String?, sessionIDs: Set<String>): Boolean =
        tag.startsWith("$ref:") && sessionID in sessionIDs
"""))
sub(F % ('system', 'system') + 'notifications/PushNotifications.kt',
    ('        if (SessionNotifications.shared.isOnScreen(message.sessionID)) return\n',
     '        if (SessionNotifications.shared.isOnScreen(ref, message.sessionID)) return\n'))
sub(F % ('system', 'system') + 'notifications/SessionNotifications.kt',
    ('    val setVisibleSession: (shown: Boolean, sessionID: String?) -> Unit = { _, _ -> },\n',
     '    val setVisibleSession: (shown: Boolean, destination: NotificationDestination?) -> Unit = { _, _ -> },\n'),
    ("""                setVisibleSession = { shown, sessionID ->
                    val id = if (shown) sessionID else null
                    if (shown || SessionNotifications.shared.visibleSessionID == sessionID) {
                        SessionNotifications.shared.visibleSessionID = id
                    }
                },
""",
     '                setVisibleSession = { shown, destination -> SessionNotifications.shared.setVisibleSession(shown, destination) },\n'),
    ("""    @Volatile var visibleSessionID: String? = null

    fun isOnScreen(sessionID: String?): Boolean = sessionID != null && sessionID == visibleSessionID
""",
     """    @Volatile private var visibleSession: NotificationDestination? = null

    internal fun setVisibleSession(shown: Boolean, destination: NotificationDestination?) {
        if (shown || visibleSession == destination) visibleSession = if (shown) destination else null
    }

    fun isOnScreen(ref: String, sessionID: String?): Boolean {
        val visible = visibleSession ?: return false
        return visible.sessionID == sessionID && savedRef(visible.serverKey) == ref
    }
"""))
sub(T % ('feature/drawer', 'feature/drawer') + 'DrawerPerfGateTests.kt',
    ('        val others = listOf(DrawerOtherServer(other, snapshot))\n',
     '        val others = listOf(DrawerOtherServer(other, snapshot), DrawerOtherServer(other, snapshot), DrawerOtherServer(server, snapshot))\n'),
    ("""            "Every server's sessions by date, a session both servers list shown once",
            listOf("header-Recents", "session-r4", "session-a3", "session-r2", "session-a1"),
            sessionKeys(merged),
        )
        assertTrue(merged.rows.getValue("r4").remote)
        assertEquals(Indicator.running, merged.rows.getValue("r4").indicator)
        assertFalse(merged.rows.getValue("a1").remote)
        assertTrue(merged.rows.values.all { it.serverLabel != null })

        assertEquals(
            "Pins, Open and Hide follow the other server's keys",
            listOf("header-Pinned", "session-r4", "header-Open", "session-r2", "header-Recents", "session-a3"),
            sessionKeys(
                build(
                    state.copy(
                        pinnedSessionKeys = listOf("$otherID|r4"),
                        openSessionKeys = listOf("$otherID|r2"),
                        hiddenSessionKeys = keys("a1").toSet(),
                    ),
                    flat,
                ),
            ),
        )

        val grouped = flat.copy(grouping = SessionListGrouping.Project)
        assertEquals(
            "A project two servers share is a group on each",
            listOf("project-$otherID|pa", "session-r4", "session-r2", "project-pa", "session-a3", "session-a1"),
            sessionKeys(build(state, grouped)),
        )
        assertEquals(
            listOf("project-$otherID|pa", "session-r4", "session-r2"),
            sessionKeys(build(state.copy(drawerProject = alpha, drawerProjectServer = other, sessionPages = SessionPages(older = SessionPageCursor(next = "cursor"))), grouped)),
        )
""",
     """            "The same session ID on different servers has two rows, even if a server was saved twice",
            listOf("header-Recents", "session-$otherID|a1", "session-$otherID|r4", "session-a3", "session-$otherID|r2", "session-a1"),
            sessionKeys(merged),
        )
        assertEquals(Indicator.running, merged.rows.getValue("$otherID|r4").indicator)
        val localRow = merged.rows.getValue("a1")
        val remoteRow = merged.rows.getValue("$otherID|a1")
        assertFalse(localRow.remote)
        assertTrue(remoteRow.remote)
        assertEquals(server, localRow.server)
        assertEquals(other, remoteRow.server)
        assertEquals("a1", remoteRow.session.id)
        assertTrue(merged.rows.values.all { it.serverLabel != null })
        assertTrue(localRow.serverLabel != remoteRow.serverLabel)
        assertEquals(merged.rows.keys, build(state, flat.copy(grouping = SessionListGrouping.Date)).rows.keys)

        val split = build(
            state.copy(
                pinnedSessionKeys = keys("a1") + "$otherID|r4",
                openSessionKeys = keys("a3") + "$otherID|a1",
                hiddenSessionKeys = setOf("$otherID|r2"),
            ),
            flat,
        )
        assertEquals(
            "Pins, Open and Hide follow each server's keys",
            listOf("header-Pinned", "session-a1", "session-$otherID|r4", "header-Open", "session-a3", "session-$otherID|a1"),
            sessionKeys(split),
        )
        assertTrue(split.rows.values.all { it.serverLabel != null })
        assertTrue(split.rows.getValue("a1").isPinnedSection)
        assertTrue(split.rows.getValue("$otherID|a1").closable)
        val open = build(state.copy(openSessionKeys = keys("a1") + "$otherID|a1"), flat)
        assertEquals(setOf("a1", "$otherID|a1"), open.rows.filterValues { it.closable }.keys)
        val hidden = build(state.copy(hiddenSessionKeys = keys("a1").toSet()), flat)
        assertFalse("a1" in hidden.rows)
        assertTrue("$otherID|a1" in hidden.rows)

        val grouped = flat.copy(grouping = SessionListGrouping.Project)
        val projects = build(state, grouped)
        assertEquals(
            "A project two servers share is a group on each",
            listOf("project-$otherID|pa", "session-$otherID|a1", "session-$otherID|r4", "session-$otherID|r2", "project-pa", "session-a3", "session-a1"),
            sessionKeys(projects),
        )
        assertEquals(localRow.serverLabel, projects.projects.getValue("pa").serverLabel)
        assertEquals(remoteRow.serverLabel, projects.projects.getValue("$otherID|pa").serverLabel)
        val scoped = state.copy(drawerProject = alpha, drawerProjectServer = other, sessionPages = SessionPages(older = SessionPageCursor(next = "cursor")))
        assertEquals(
            listOf("project-$otherID|pa", "session-$otherID|a1", "session-$otherID|r4", "session-$otherID|r2"),
            sessionKeys(build(scoped, grouped)),
        )
        assertEquals(listOf("project-pa", "session-a3", "session-a1"), sessionKeys(build(state.copy(drawerProject = alpha), grouped)))
        val activeOnly = build(scoped, grouped.copy(otherServers = emptyList()))
        assertEquals(setOf("a1", "a3"), activeOnly.rows.keys)
        assertTrue(activeOnly.rows.values.all { it.serverLabel == null && !it.remote })
"""),
    ('            listOf("header-Open", "session-a1", remoteHeader, "session-r", "project-pa"),\n',
     '            listOf("header-Open", "session-a1", remoteHeader, "session-${other.persistenceID}|r", "project-pa"),\n'))
sub(T % ('feature/drawer', 'feature/drawer') + 'HomeFeatureTests.kt',
    ("""                removeAll = {},
                removeNeedsInput = {},
""",
     """                removeAll = { _, _ -> },
                removeNeedsInput = { _, _ -> },
"""))
sub(T % ('feature/drawer', 'feature/drawer') + 'HomeFeatureTestsDrawer.kt',
    ('import ai.opencode.feature.session.withPendingFiles\n',
     """import ai.opencode.feature.session.withPendingFiles
import ai.opencode.feature.settings.HomeSettingsFeature
"""),
    ('import ai.opencode.server.model.OpenCodeDelivery\n',
     """import ai.opencode.server.model.OpenCodeDelivery
import ai.opencode.server.model.OpenCodeProject
"""),
    ('    fun otherServersSessionsAreReadForTheSessionList() = homeTest { h ->\n',
     '    fun otherServersSessionsAreReadOnlyWhenIncluded() = homeTest { h ->\n'),
    ("""        h.setShared(SharedKeys.sessionListHiddenServerIDs, setOf(otherServer.persistenceID))
        store.send(Action.SessionDrawerArrived(isOpen = true))
        settle()
        assertEquals("a server switched off isn't read", 0, reads)

        h.setShared(SharedKeys.sessionListHiddenServerIDs, emptySet())
        store.send(Action.SessionDrawerArrived(isOpen = true))
""",
     """        store.send(Action.SessionDrawerArrived(isOpen = true))
        settle()
        assertEquals("only the connected server is shown by default", 0, reads)

        val showOther = HomeSettingsFeature.Action.SessionListServerShownChanged(otherServer.persistenceID, true)
        store.send(Action.Settings(showOther))
"""),
    ("""        assertEquals("a server just asked isn't asked again", 1, reads)

""",
     """        assertEquals("a server just asked isn't asked again", 1, reads)

        store.send(Action.DrawerProjectChanged(OpenCodeProject("project", "Project", "/project"), otherServer))
        assertEquals(otherServer, store.state.drawerProjectServer)
        store.send(Action.Settings(showOther.copy(on = false)))
        assertNull(store.state.drawerProject)
        assertNull(store.state.drawerProjectServer)
        store.send(Action.OtherServerSnapshotLoaded(otherServer, snapshot(listOf(theirs))))
        assertNull(h.shared(ServerSharedKeys.cachedHomeSnapshots)[otherServer.persistenceID])
        store.send(Action.SessionDrawerArrived(isOpen = true))
        settle()
        assertEquals(1, reads)

        h.setShared(SharedKeys.sessionListIncludedServerIDs, setOf(otherServer.persistenceID))
"""))
sub(T % ('feature/settings', 'feature/settings') + 'HomeChildFeatureTests.kt',
    ("""package ai.opencode.feature.settings

""",
     """package ai.opencode.feature.settings

import ai.opencode.core.sharing.SharedKey
import ai.opencode.core.sharing.SharedKeys
"""),
    ('    private val server = OpenCodeServer(url = "https://home.example", username = "", password = "")\n',
     """    private val server = OpenCodeServer(url = "https://home.example", username = "", password = "")

    @Test fun additionalSessionServersRequireOptInEvenAfterAnUpgrade() = runTest {
        val shared = SettingsTestShared()
        val included = SharedKeys.sessionListIncludedServerIDs
        val legacy = SharedKey.appStorage<Set<String>>("session-list-hidden-servers", emptySet())
        shared.set(legacy, setOf("old-server"))
        val store = TestStore(HomeSettingsFeature.State(server = server), HomeSettingsFeature(), this) {
            this[SharedStore] = shared.store
        }
        assertEquals(emptySet<String>(), shared.get(included))
        store.send(HomeSettingsFeature.Action.SessionListServerShownChanged(server.persistenceID, true))
        assertEquals(emptySet<String>(), shared.get(included))
        store.send(HomeSettingsFeature.Action.SessionListServerShownChanged("office", true))
        store.send(HomeSettingsFeature.Action.SessionListServerShownChanged("laptop", true))
        assertEquals(setOf("office", "laptop"), shared.get(included))
        store.send(HomeSettingsFeature.Action.SessionListServerShownChanged("office", false))
        assertEquals(setOf("laptop"), shared.get(included))
        store.finish()
    }
"""))
sub('docs/parity/core.md',
    ('(AppStorage `session-list-shows-open`, on by default) and `sessionListGrouping` (AppStorage `session-list-grouping`, `SessionListGrouping` none / date / project) and `sessionListHiddenServerIDs` (AppStorage `session-list-hidden-servers`, the saved servers left out of the list; empty by default',
     '(AppStorage `session-list-shows-open`, off by default) and `sessionListGrouping` (AppStorage `session-list-grouping`, `SessionListGrouping` none / date / project) and `sessionListIncludedServerIDs` (AppStorage `session-list-included-servers`, extra servers the user chose to include, empty by default even on upgrade'))
sub('docs/parity/drawer.md',
    ('removed Show Welcome with Welcome Preview',
     'removed Show Welcome with Welcome Preview. Runleaf reads other servers only when selected for the regular list and clears the project filter when its server is deselected'),
    ('project ID for the lifetime of the window',
     'project ID for the lifetime of the window. Late snapshots from deselected servers are ignored'),
    ('or the app beside a docked sidebar',
     'or the app beside a docked sidebar. Runleaf adds cached sessions from other servers only for server IDs selected in Settings'),
    ('`welcomeMark` parameter with Welcome Preview',
     '`welcomeMark` parameter with Welcome Preview. Switching servers resets the session stack, selection, pending session ID and Archived page'),
    ('`homeOpensSettingsConnectionsFromDelegateAndRefreshesModelsOnChange`',
     '`homeOpensSettingsConnectionsFromDelegateAndRefreshesModelsOnChange`. Runleaf tests opt-in snapshot reads, late responses and project filter cleanup'))
sub('docs/parity/settings.md',
    ('Sessions (`SessionListShowsOpenChanged`, on by default), and with several saved servers a Show Sessions From section with a switch per server (`SessionListServerShownChanged`; the server in use stays on), the first five until Show All',
     'Sessions (`SessionListShowsOpenChanged`, off by default), and with several saved servers a Show Sessions From section with a switch per server (`SessionListServerShownChanged`; only the connected server starts on and stays on), the first five until Show All. Inbox Sidebar always shows one server and hides these switches'),
    ('Home connection half changed (drawer)',
     'Home connection half changed (drawer). Runleaf tests that additional servers require an explicit selection on upgrade'))
sub('docs/parity/system.md',
    ("activity” on Session Updates. The tap intent targets the unexported `SystemActionActivity`. `remove` clears a session's notifications by the session and message type each one carries, and `removeStale` the ones",
     'activity” on Session Updates. The tap intent identifies the server and session and targets the unexported `SystemActionActivity`. Runleaf suppresses and removes notifications only for the matching server and session. `removeStale` clears notifications'))
wr(T % ('feature/system', 'feature/system') + 'notifications/ServerScopedPushTests.kt', """package ai.opencode.feature.system.notifications

import ai.opencode.core.dependencies.DependencyValues
import ai.opencode.core.sharing.SharedStore
import ai.opencode.core.testing.TestIsolationRule
import ai.opencode.feature.system.NotificationDestination
import ai.opencode.feature.system.intents.SystemActionActivity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ServerScopedPushTests {
    @get:Rule val isolation = TestIsolationRule()

    @Test fun notificationTapsHaveDistinctIntentIdentities() {
        val context = RuntimeEnvironment.getApplication()
        val first = SystemActionActivity.pushIntent(context, "one", "rl-same")
        assertFalse(first.filterEquals(SystemActionActivity.pushIntent(context, "two", "rl-same")))
        assertTrue(first.filterEquals(SystemActionActivity.pushIntent(context, "one", "rl-same")))
    }

    @Test fun onlyTheVisibleServersPushIsSuppressedAfterSwitching() {
        val values = DependencyValues.testing().update { this[SharedStore] = SharedStore.inMemory() }
        DependencyValues.withValues(values) {
            val notifications = SessionNotifications { _, _ -> }
            val first = notifications.ref("one")
            val second = notifications.ref("two")
            val a = NotificationDestination("one", "rl-same")
            val b = NotificationDestination("two", "rl-same")
            notifications.setVisibleSession(true, a)
            assertTrue(notifications.isOnScreen(first, a.sessionID))
            assertFalse(notifications.isOnScreen(second, a.sessionID))
            notifications.setVisibleSession(true, b)
            notifications.setVisibleSession(false, a)
            assertTrue(notifications.isOnScreen(second, b.sessionID))
            assertFalse(notifications.isOnScreen(first, b.sessionID))
            notifications.setVisibleSession(false, b)
            assertFalse(notifications.isOnScreen(second, b.sessionID))
        }
    }

    @Test fun dismissalRequiresBothTheServerAndSession() {
        val ids = setOf("rl-same")
        assertTrue(SessionPushNotifications.matchesSession("one", "one:msg", "rl-same", ids))
        assertFalse(SessionPushNotifications.matchesSession("one", "one2:msg", "rl-same", ids))
        assertFalse(SessionPushNotifications.matchesSession("one", "one:msg", "rl-other", ids))
    }
}
""")
