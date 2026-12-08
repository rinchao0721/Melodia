package com.lin0721.linmusic.core.plugin

import com.lin0721.linmusic.core.ui.skin.PaletteToken
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PlayerLayoutTest {

    private fun json(text: String) = Json.parseToJsonElement(text) as JsonObject

    private fun parse(area: PlayerLayoutArea, text: String) = PlayerLayoutParser.parse(area, json(text))

    @Test
    fun `portrait and landscape page and canvas selections are independent`() {
        val portrait = (parse(PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"frame":{"canvas":"background/portrait.js"},"layout":{"type":"controls"}}""") as PlayerLayoutParseResult.Success).spec
            .copy(separateLandscape = true)
        val wide = (parse(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE,
            """{"frame":{"canvas":"background/wide.js","canvasColors":{"glow":"#FF0000"},"cards":false},"layout":{"type":"controls"}}""") as PlayerLayoutParseResult.Success).spec
            .copy(separateLandscape = true)
        val layouts = mapOf(PlayerLayoutArea.ANDROID_FULL_PLAYER to portrait, PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE to wide)
        assertEquals("background/portrait.js", layouts.androidPlayerLayout(false)?.frame?.canvas)
        assertEquals("background/wide.js", layouts.androidPlayerLayout(true)?.frame?.canvas)
        assertNull((layouts - PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE).androidPlayerLayout(true))
        assertNull((layouts - PlayerLayoutArea.ANDROID_FULL_PLAYER).androidPlayerLayout(false))
        assertEquals(wide, (layouts - PlayerLayoutArea.ANDROID_FULL_PLAYER).androidPlayerLayout(true))
        assertTrue(wide.frame.canvasColors.containsKey("glow"))
    }

    @Test
    fun `1_10 以前的插件横屏沿用竖屏布局`() {
        val legacyPortrait = (parse(PlayerLayoutArea.ANDROID_FULL_PLAYER, """{"type":"controls"}""") as PlayerLayoutParseResult.Success).spec
        val legacyWide = (parse(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE, """{"type":"controls"}""") as PlayerLayoutParseResult.Success).spec
        val newWide = legacyWide.copy(separateLandscape = true)
        assertEquals(legacyPortrait, mapOf(PlayerLayoutArea.ANDROID_FULL_PLAYER to legacyPortrait).androidPlayerLayout(true))
        assertEquals(legacyPortrait, mapOf(PlayerLayoutArea.ANDROID_FULL_PLAYER to legacyPortrait, PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE to newWide).androidPlayerLayout(true))
        // 旧插件的宽屏区域只用于平板两栏左栏，不进手机横屏整页
        assertNull(mapOf(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE to legacyWide).androidPlayerLayout(true))
        assertEquals(newWide, mapOf(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE to newWide).androidPlayerLayout(true))
    }

    @Test
    fun `load 按清单 apiVersion 标记横屏独立`() {
        val folder = Files.createTempDirectory("landscape-plugin").toFile()
        try {
            fun loaded(apiVersion: String): PlayerLayoutSpec {
                val extra = if (apiVersion.isEmpty()) "" else ""","apiVersion":"$apiVersion""""
                val parsed = PluginParser.parse("""{"format":2,"id":"com.test.landscape","name":"L","version":"1"$extra,"contributes":{"playerLayouts":{"android.fullPlayer":{"type":"controls"}}}}""", folder, PluginPlatform.ANDROID) as PluginParseResult.Success
                return (PlayerLayoutParser.load(parsed.manifest, PlayerLayoutArea.ANDROID_FULL_PLAYER) as PlayerLayoutParseResult.Success).spec
            }
            assertEquals(false, loaded("").separateLandscape)
            assertEquals(false, loaded("1.9").separateLandscape)
            assertEquals(true, loaded("1.10").separateLandscape)
        } finally { folder.deleteRecursively() }
    }

    @Test
    fun `wide host content retains its independently declared background`() {
        val result = parse(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE,
            """{"layout":"host","frame":{"split":0.5,"canvas":"background/wide.js","canvasColors":{"glow":"#AABBCC"}}}""") as PlayerLayoutParseResult.Success
        assertTrue(result.spec.hostContent)
        assertTrue(result.warnings.isEmpty())
        assertEquals(0.5f, result.frame.split)
        assertEquals("background/wide.js", result.frame.canvas)
    }

    @Test
    fun `unknown frame field is ignored with a warning`() {
        for (area in listOf(PlayerLayoutArea.ANDROID_FULL_PLAYER, PlayerLayoutArea.ANDROID_LYRICS)) {
            val result = parse(area,
                """{"frame":{"fluid":{"speed":1}},"layout":{"type":"column","children":[{"type":"controls"},{"type":"lyricsView"}]}}""") as PlayerLayoutParseResult.Success
            assertEquals(PlayerLayoutFrame.Default, result.frame)
            assertTrue(result.warnings.any { it.contains("fluid") })
        }
    }

    @Test
    fun `lyric colors are opt in and contain no effect defaults`() {
        val original = parse(PlayerLayoutArea.ANDROID_LYRICS,
            """{"type":"lyricsView"}""") as PlayerLayoutParseResult.Success
        assertNull(original.frame.sungColor)
        assertNull(original.frame.unsungColor)
        assertNull(original.frame.harmonySungColor)
        assertNull(original.frame.harmonyUnsungColor)
        assertNull(original.frame.translationColor)
        assertNull(original.frame.romanizationColor)
        val styled = parse(PlayerLayoutArea.ANDROID_LYRICS,
            """{"frame":{"sungColor":{"mix":["cover.base","#FFFFFF"],"amount":0.4},"unsungColor":"#73202124","harmonySungColor":{"light":"#D1202124","dark":"#D1FFFFFF"},"harmonyUnsungColor":"#38202124"},"layout":{"type":"lyricsView"}}""") as PlayerLayoutParseResult.Success
        assertTrue(styled.warnings.isEmpty())
        assertTrue(styled.frame.sungColor is LayoutColor.Mix)
        assertTrue(styled.frame.unsungColor is LayoutColor.Fixed)
        assertTrue(styled.frame.harmonySungColor is LayoutColor.Fixed)
        assertTrue(styled.frame.harmonyUnsungColor is LayoutColor.Fixed)
        val invalid = parse(PlayerLayoutArea.ANDROID_LYRICS,
            """{"frame":{"harmonySungColor":false,"harmonyUnsungColor":[]},"layout":{"type":"lyricsView"}}""") as PlayerLayoutParseResult.Success
        assertNull(invalid.frame.harmonySungColor)
        assertNull(invalid.frame.harmonyUnsungColor)
        assertEquals(2, invalid.warnings.size)
        val mini = parse(PlayerLayoutArea.ANDROID_MINI_PLAYER,
            """{"layout":"host","frame":{"harmonySungColor":"#FFFFFF"}}""") as PlayerLayoutParseResult.Success
        assertNull(mini.frame.harmonySungColor)
        assertTrue(mini.warnings.any { it.contains("harmonySungColor") })
    }

    @Test
    fun `mini host content is opt in and preserves frame gradient`() {
        val result = parse(PlayerLayoutArea.ANDROID_MINI_PLAYER,
            """{"layout":"host","frame":{"background":{"gradient":[{"mix":["cover.base","#FFFFFF"],"amount":{"light":0.95,"dark":0.2}},"cover.base"],"angle":90},"contentColor":{"light":"#202124","dark":"#FFFFFF"}}}""") as PlayerLayoutParseResult.Success
        assertTrue(result.spec.hostContent)
        assertTrue(result.warnings.isEmpty())
        val gradient = (result.frame.background as FrameBackground.Fill).fill as LayoutFill.Gradient
        val mix = gradient.colors.first() as LayoutColor.Mix
        assertEquals(0.95f, mix.lightAmount)
        assertEquals(0.2f, mix.darkAmount)
        assertTrue(result.frame.contentColor is LayoutColor.Fixed)
        assertTrue(parse(PlayerLayoutArea.ANDROID_FULL_PLAYER, """{"layout":"host"}""") is PlayerLayoutParseResult.Failure)
        val original = parse(PlayerLayoutArea.ANDROID_MINI_PLAYER, """{"type":"controls"}""") as PlayerLayoutParseResult.Success
        assertEquals(false, original.spec.hostContent)
        assertEquals(FrameBackground.Host, original.frame.background)
        assertNull(original.frame.contentColor)
    }

    @Test
    fun `lyrics host layout preserves plugin frame`() {
        val result = parse(PlayerLayoutArea.ANDROID_LYRICS,
            """{
                "layout": "host",
                "frame": {
                    "canvas": "background/fluid.js",
                    "sungColor": "cover.base",
                    "unsungColor": "#99202124",
                    "translationColor": {"light": "#526480", "dark": "#B9CCE8"},
                    "romanizationColor": {"mix": ["cover.base", "#FFFFFF"], "amount": 0.5}
                }
            }""") as PlayerLayoutParseResult.Success
        assertTrue(result.spec.hostContent)
        assertTrue(result.warnings.isEmpty())
        assertEquals("background/fluid.js", result.frame.canvas)
        assertTrue(result.frame.sungColor is LayoutColor.Cover)
        assertTrue(result.frame.unsungColor is LayoutColor.Fixed)
        assertTrue(result.frame.translationColor is LayoutColor.Fixed)
        assertTrue(result.frame.romanizationColor is LayoutColor.Mix)
    }

    @Test
    fun `color adjustment parses theme values and rejects invalid input`() {
        val color = LayoutStyleParser.color(json("""{"adjust":"cover.base","hue":-30,"saturation":{"light":1.15,"dark":1}}""")) as LayoutColor.Adjust
        assertEquals(330f, color.lightHue)
        assertEquals(1.15f, color.lightSaturation)
        assertEquals(1f, color.darkSaturation)
        assertNull(LayoutStyleParser.color(json("""{"adjust":"cover.base","saturation":{"light":1}}""")))
        assertNull(LayoutStyleParser.color(json("""{"adjust":"cover.base","hue":"30"}""")))
        var nested = "\"cover.base\""
        repeat(6) { nested = """{"adjust":$nested}""" }
        assertNull(LayoutStyleParser.color(json(nested)))
    }

    @Test
    fun `HSL adjustment rotates hue and preserves lightness alpha and gray`() {
        val red = androidx.compose.ui.graphics.Color(1f, 0f, 0f, 0.5f)
        val green = red.adjustHsl(120f, 1f)
        assertEquals(0f, green.red, 0.001f)
        assertEquals(1f, green.green, 0.001f)
        assertEquals(red.alpha, green.alpha, 0.001f)
        val gray = red.adjustHsl(0f, 0f)
        assertEquals(0.5f, gray.red, 1f / 255f)
        assertEquals(gray.red, gray.green, 0.001f)
        assertEquals(gray, gray.adjustHsl(90f, 2f))
        val base = androidx.compose.ui.graphics.Color(0xFF1F3346)
        val richer = base.adjustHsl(0f, 1.15f)
        assertTrue(richer.blue - richer.red > base.blue - base.red)
        assertEquals(base.blue + base.red, richer.blue + richer.red, 2f / 255f)
    }

    @Test
    fun `hue palette selects wrap boundary neutral and ignores brightness`() {
        val palette = LayoutStyleParser.color(json("""{"huePalette":"cover.base","minSaturation":0.16,"neutral":"#777777","stops":[{"hue":15,"color":"#FF0000"},{"hue":195,"color":"#0000FF"}]}""")) as LayoutColor.HuePalette
        fun pick(hex: Long) = (palette.select(androidx.compose.ui.graphics.Color(hex)) as LayoutColor.Fixed).light
        assertEquals(pick(0xFF0000FF), pick(0xFFFF0000)) // below first stop wraps to last
        assertEquals(pick(0xFFFF8000), pick(0xFF804000)) // same hue, different brightness
        assertEquals(androidx.compose.ui.graphics.Color(0xFF777777), pick(0xFF777D87))
        assertEquals(androidx.compose.ui.graphics.Color(0xFFFF0000), pick(0xFF00FF00))
        assertNull(LayoutStyleParser.color(json("""{"huePalette":"cover.base","minSaturation":0.16,"neutral":"#777777","stops":[]}""")))
        assertNull(LayoutStyleParser.color(json("""{"huePalette":"cover.base","minSaturation":2,"neutral":"#777777","stops":[{"hue":0,"color":"#FFFFFF"}]}""")))
        assertNull(LayoutStyleParser.color(json("""{"huePalette":"cover.base","minSaturation":0.1,"neutral":"#777777","stops":[{"hue":100,"color":"#FFFFFF"},{"hue":50,"color":"#000000"}]}""")))
        val frame = parse(PlayerLayoutArea.ANDROID_LYRICS,
            """{"layout":"host","frame":{"canvasColors":{"glow1":"#FFAACC"}}}""") as PlayerLayoutParseResult.Success
        assertTrue(frame.warnings.isEmpty())
        assertTrue(frame.frame.canvasColors["glow1"] is LayoutColor.Fixed)
        val invalid = parse(PlayerLayoutArea.ANDROID_LYRICS,
            """{"layout":"host","frame":{"canvasColors":{"bad-name":"#FFAACC"}}}""") as PlayerLayoutParseResult.Success
        assertTrue(invalid.warnings.isNotEmpty())
    }

    @Test
    fun `mixed colors reject malformed and excessively nested values`() {
        assertNull(LayoutStyleParser.color(json("""{"mix":["cover.base"],"amount":0.5}""")))
        assertNull(LayoutStyleParser.color(json("""{"mix":["cover.base","#FFFFFF"],"amount":{"light":0.5}}""")))
        var nested = "\"cover.base\""
        repeat(6) { nested = """{"mix":[$nested,"#FFFFFF"],"amount":0.5}""" }
        assertNull(LayoutStyleParser.color(json(nested)))
        val mix = LayoutStyleParser.color(json("""{"mix":["cover.base","#FFFFFF"],"amount":5}""")) as LayoutColor.Mix
        assertEquals(1f, mix.lightAmount)
        assertEquals(1f, mix.darkAmount)
    }

    @Test
    fun `canvas paths are restricted and script is loaded only from plugin files`() {
        assertTrue(PluginPaths.isAllowed("background/fluid.js"))
        for (path in listOf("background/../main.js", "background/a/b.js", "background/a.html", "https://x/a.js")) {
            assertEquals(false, PluginPaths.isBackground(path))
        }
        val result = parse(PlayerLayoutArea.ANDROID_LYRICS,
            """{"frame":{"canvas":"background/fluid.js","sungColor":"cover.base"},"layout":{"type":"lyricsView"}}""") as PlayerLayoutParseResult.Success
        assertEquals("background/fluid.js", result.frame.canvas)
        assertTrue(result.warnings.isEmpty())
        val invalid = parse(PlayerLayoutArea.ANDROID_LYRICS,
            """{"frame":{"canvas":"../a.js"},"layout":{"type":"lyricsView"}}""") as PlayerLayoutParseResult.Success
        assertNull(invalid.frame.canvas)
        assertTrue(invalid.warnings.isNotEmpty())
        val folder = Files.createTempDirectory("canvas-plugin").toFile()
        try {
            File(folder, "background").mkdirs()
            val file = File(folder, "background/fluid.js").apply { writeText("background.render = () => {};") }
            val parsed = PluginParser.parse("""{"format":2,"id":"com.test.canvas","name":"Canvas","version":"1","apiVersion":"1.10","contributes":{"playerLayouts":{"android.lyrics":{"frame":{"canvas":"background/fluid.js"},"layout":{"type":"lyricsView"}}}}}""", folder, PluginPlatform.ANDROID) as PluginParseResult.Success
            val loaded = PlayerLayoutParser.load(parsed.manifest, PlayerLayoutArea.ANDROID_LYRICS) as PlayerLayoutParseResult.Success
            assertEquals(file.readText(), loaded.spec.canvasScript)
            file.delete()
            assertTrue(PlayerLayoutParser.load(parsed.manifest, PlayerLayoutArea.ANDROID_LYRICS) is PlayerLayoutParseResult.Failure)
        } finally { folder.deleteRecursively() }
    }

    private val validBar = """
        {"type":"row","padding":[0,16],"spacing":12,"align":"center","height":96,"children":[
            {"type":"cover","shape":"circle","maxSize":64},
            {"type":"songInfo","weight":1,"lines":2},
            {"type":"column","weight":2,"align":"center","children":[
                {"type":"controls","buttons":["previous","playPause","next"],"size":"large"},
                {"type":"progress","showTime":false}
            ]},
            {"type":"actions","buttons":["queue","volume"]}
        ]}
    """.trimIndent()

    @Test
    fun `合法的播放栏布局解析出完整的树`() {
        val result = parse(PlayerLayoutArea.DESKTOP_PLAYER_BAR, validBar) as PlayerLayoutParseResult.Success
        val root = result.root
        assertEquals(LayoutNodeType.ROW, root.type)
        assertEquals(LayoutPadding(0f, 16f, 0f, 16f), root.padding)
        assertEquals(96f, root.height)
        assertEquals(LayoutShape.CIRCLE, root.children[0].shape)
        assertEquals(2, root.children[1].maxLines)
        val controls = root.children[2].children[0]
        assertEquals(listOf("previous", "playPause", "next"), controls.buttons)
        assertEquals(LayoutSize.LARGE, controls.size)
        assertEquals(false, root.children[2].children[1].showTime)
        assertTrue(result.warnings.isEmpty())
    }

    @Test
    fun `缺少必需组件时整个区域无效`() {
        val noProgress = """{"type":"row","children":[{"type":"controls"}]}"""
        assertTrue((parse(PlayerLayoutArea.DESKTOP_PLAYER_BAR, noProgress) as PlayerLayoutParseResult.Failure).reason.contains("进度条"))
        val noPlay = """{"type":"row","children":[{"type":"controls","buttons":["next"]},{"type":"progress"}]}"""
        assertTrue((parse(PlayerLayoutArea.DESKTOP_PLAYER_BAR, noPlay) as PlayerLayoutParseResult.Failure).reason.contains("播放/暂停"))
        assertTrue(parse(PlayerLayoutArea.ANDROID_MINI_PLAYER, """{"type":"row","children":[{"type":"cover"}]}""") is PlayerLayoutParseResult.Failure)
        assertTrue(parse(PlayerLayoutArea.DESKTOP_NOW_PLAYING, """{"type":"column","children":[{"type":"cover"}]}""") is PlayerLayoutParseResult.Success)
    }

    @Test
    fun `层级与节点数超限时无效`() {
        var deep = """{"type":"controls"}"""
        repeat(PlayerLayoutParser.MAX_DEPTH) { deep = """{"type":"column","children":[$deep]}""" }
        assertTrue((parse(PlayerLayoutArea.ANDROID_FULL_PLAYER, deep) as PlayerLayoutParseResult.Failure).reason.contains("层级"))
        val many = (1..PlayerLayoutParser.MAX_NODES).joinToString(",") { """{"type":"spacer"}""" }
        val wide = """{"type":"column","children":[{"type":"controls"},$many]}"""
        assertTrue((parse(PlayerLayoutArea.ANDROID_FULL_PLAYER, wide) as PlayerLayoutParseResult.Failure).reason.contains("节点"))
    }

    @Test
    fun `不支持的组件、按钮与参数忽略并提示，数值收到边界内`() {
        val result = parse(
            PlayerLayoutArea.DESKTOP_PLAYER_BAR,
            """{"type":"row","spacing":500,"padding":[1,2,3],"background":"pane","align":"middle","children":[
                {"type":"lyricsCard"},
                {"type":"hologram"},
                {"type":"controls","buttons":["playPause","rewind"],"size":"huge"},
                {"type":"actions","buttons":["share"]},
                {"type":"progress"},
                {"type":"text","text":"${"字".repeat(60)}","lines":9,"background":"neon"}
            ]}"""
        ) as PlayerLayoutParseResult.Success
        val root = result.root
        assertEquals(64f, root.spacing)
        assertEquals(LayoutPadding.Zero, root.padding)
        assertEquals(LayoutFill.Solid(LayoutColor.Token(PaletteToken.PANE)), root.background)
        assertEquals(LayoutAlign.START, root.align)
        assertEquals(listOf(LayoutNodeType.CONTROLS, LayoutNodeType.PROGRESS, LayoutNodeType.TEXT), root.children.map { it.type })
        assertEquals(listOf("playPause"), root.children[0].buttons)
        assertEquals(40, root.children[2].text.length)
        assertEquals(4, root.children[2].maxLines)
        assertNull(root.children[2].background)
        assertEquals(9, result.warnings.size)
    }

    @Test
    fun `未写按钮时使用本区域的全部按钮`() {
        val result = parse(
            PlayerLayoutArea.DESKTOP_PLAYER_BAR,
            """{"type":"row","children":[{"type":"controls"},{"type":"progress"},{"type":"actions"}]}"""
        ) as PlayerLayoutParseResult.Success
        assertEquals(CONTROL_BUTTONS, result.root.children[0].buttons)
        assertEquals(PlayerLayoutArea.DESKTOP_PLAYER_BAR.actionButtons, result.root.children[2].buttons)
    }

    @Test
    fun `迷你播放器只支持切歌与播放暂停`() {
        val result = parse(
            PlayerLayoutArea.ANDROID_MINI_PLAYER,
            """{"type":"row","children":[{"type":"controls","buttons":["shuffle","playPause","next"]},{"type":"lyricsCard"}]}"""
        ) as PlayerLayoutParseResult.Success
        assertEquals(listOf("playPause", "next"), result.root.children.single().buttons)
        assertEquals(2, result.warnings.size)
        val defaults = parse(PlayerLayoutArea.ANDROID_MINI_PLAYER, """{"type":"row","children":[{"type":"controls"}]}""") as PlayerLayoutParseResult.Success
        assertEquals(listOf("previous", "playPause", "next"), defaults.root.children.single().buttons)
    }

    private val minimalFull = """{"type":"column","children":[{"type":"controls","buttons":["playPause"]}]}"""

    @Test
    fun `外壳对象解析外框与变体，旧写法使用默认外框`() {
        val result = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"frame":{"header":"none","cards":false},"layout":$minimalFull,
                "variants":[{"when":{"orientation":"landscape","minWidth":600},"layout":{"type":"row","children":[{"type":"controls"}]}}]}"""
        ) as PlayerLayoutParseResult.Success
        assertEquals(LayoutHeader.NONE, result.frame.header)
        assertEquals(false, result.frame.cards)
        assertTrue(result.warnings.isEmpty())
        val spec = result.spec
        assertEquals(LayoutNodeType.ROW, spec.select(700f, landscape = true).type)
        assertEquals(LayoutNodeType.COLUMN, spec.select(500f, landscape = true).type)
        assertEquals(LayoutNodeType.COLUMN, spec.select(700f, landscape = false).type)

        val legacy = parse(PlayerLayoutArea.ANDROID_FULL_PLAYER, minimalFull) as PlayerLayoutParseResult.Success
        assertEquals(PlayerLayoutFrame.Default, legacy.frame)
        assertTrue(legacy.variants.isEmpty())
    }

    @Test
    fun `外框字段按区域过滤，取值收到边界内`() {
        val wide = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE,
            """{"frame":{"split":0.9,"cards":false,"radius":12},"layout":$minimalFull}"""
        ) as PlayerLayoutParseResult.Success
        assertEquals(0.7f, wide.frame.split)
        assertEquals(false, wide.frame.cards)
        assertEquals(1, wide.warnings.size)
        assertTrue(wide.warnings.single().contains("radius"))

        val mini = parse(
            PlayerLayoutArea.ANDROID_MINI_PLAYER,
            """{"frame":{"background":"cardSurface","radius":[12,12,0,0],"shadow":false,"border":"no"},
                "layout":{"type":"row","children":[{"type":"controls"}]}}"""
        ) as PlayerLayoutParseResult.Success
        assertEquals(FrameBackground.Fill(LayoutFill.Solid(LayoutColor.Token(PaletteToken.CARD_SURFACE))), mini.frame.background)
        assertEquals(LayoutCorners(12f, 12f, 0f, 0f), mini.frame.corners)
        assertEquals(false, mini.frame.shadow)
        assertTrue(mini.frame.border)
        assertEquals(1, mini.warnings.size)

        val bar = parse(PlayerLayoutArea.DESKTOP_PLAYER_BAR, """{"frame":{"header":"none"},"layout":$validBar}""") as PlayerLayoutParseResult.Success
        assertEquals(PlayerLayoutFrame.Default, bar.frame)
        assertEquals(1, bar.warnings.size)
    }

    @Test
    fun `无效的变体只跳过这一条`() {
        val result = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"layout":$minimalFull,"variants":[
                {"when":{"minWidth":600},"layout":{"type":"column","children":[{"type":"cover"}]}},
                {"when":{"tilt":1},"layout":$minimalFull},
                {"layout":$minimalFull},
                {"when":{"maxWidth":400},"layout":$minimalFull},
                {"when":{"minWidth":1},"layout":$minimalFull}
            ]}"""
        ) as PlayerLayoutParseResult.Success
        assertEquals(1, result.variants.size)
        assertEquals(400f, result.variants.single().condition.maxWidth)
        // 第一条缺少播放键、第二条条件无效（两条提示）、第三条缺少条件、超出条数
        assertEquals(5, result.warnings.size)
    }

    @Test
    fun `外壳缺少有效 layout 时区域无效，未知字段与无效动效提示`() {
        assertTrue(parse(PlayerLayoutArea.ANDROID_FULL_PLAYER, """{"layout":"ui/a.json"}""") is PlayerLayoutParseResult.Failure)
        val result = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"styles":{},"theme":1,"layout":{"type":"column","children":[{"type":"controls","animation":"spin","onTap":"next"}]}}"""
        ) as PlayerLayoutParseResult.Success
        assertEquals(LayoutAction.Host(HostAction.NEXT), result.root.children.single().onTap)
        assertEquals(2, result.warnings.size)
    }

    @Test
    fun `分页器不能嵌套，页数与初始页收到边界内`() {
        val pages = (1..6).joinToString(",") { """{"type":"spacer"}""" }
        val result = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"type":"column","children":[
                {"type":"pager","indicator":"dots","initialPage":9,"children":[$pages,{"type":"pager","children":[{"type":"spacer"}]}]},
                {"type":"pager","children":[]},
                {"type":"controls"}
            ]}"""
        ) as PlayerLayoutParseResult.Success
        val pager = result.root.children.first()
        assertEquals(LayoutNodeType.PAGER, pager.type)
        assertEquals(5, pager.children.size)
        assertEquals(PagerIndicator.DOTS, pager.indicator)
        assertEquals(4, pager.initialPage)
        assertEquals(listOf(LayoutNodeType.PAGER, LayoutNodeType.CONTROLS), result.root.children.map { it.type })
        assertEquals(3, result.warnings.size)

        val mini = parse(PlayerLayoutArea.ANDROID_MINI_PLAYER, """{"type":"row","children":[{"type":"pager","children":[{"type":"spacer"}]},{"type":"controls"}]}""")
        assertEquals(1, (mini as PlayerLayoutParseResult.Success).warnings.size)
    }

    @Test
    fun `尺寸、排列、位置与分角圆角`() {
        val result = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"type":"box","children":[
                {"type":"row","width":"45%","height":"150%","maxWidth":2000,"minHeight":20,"arrange":"spaceEvenly","children":[{"type":"controls"}]},
                {"type":"cover","alignSelf":"bottomEnd","offset":[300,-8],"shape":"rounded","radius":[16,16,0,0]},
                {"type":"spacer","width":"wide","offset":[1],"radius":[1,2],"arrange":"around","alignSelf":"middle"}
            ]}"""
        ) as PlayerLayoutParseResult.Success
        val row = result.root.children[0]
        assertEquals(0.45f, row.widthFraction)
        assertEquals(1f, row.heightFraction)
        assertNull(row.width)
        assertEquals(1000f, row.maxWidth)
        assertEquals(20f, row.minHeight)
        assertEquals(LayoutArrange.SPACE_EVENLY, row.arrange)
        val cover = result.root.children[1]
        assertEquals(LayoutPosition.BOTTOM_END, cover.alignSelf)
        assertEquals(200f, cover.offsetX)
        assertEquals(-8f, cover.offsetY)
        assertEquals(LayoutCorners(16f, 16f, 0f, 0f), cover.corners)
        val spacer = result.root.children[2]
        assertNull(spacer.widthFraction)
        assertNull(spacer.corners)
        assertEquals(5, result.warnings.size)
    }

    @Test
    fun `时间、歌词视图与迷你条歌词按区域开放`() {
        val full = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"type":"column","children":[{"type":"time","format":"both","style":"caption"},{"type":"time","format":"elapsed"},{"type":"lyricsView"},{"type":"controls"}]}"""
        ) as PlayerLayoutParseResult.Success
        assertEquals(TimeFormat.BOTH, full.root.children[0].timeFormat)
        assertEquals(LayoutTextStyle.CAPTION, full.root.children[0].textStyle)
        assertEquals(TimeFormat.POSITION, full.root.children[1].timeFormat)
        assertEquals(LayoutNodeType.LYRICS_VIEW, full.root.children[2].type)
        assertEquals(1, full.warnings.size)

        val wide = parse(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE, """{"type":"column","children":[{"type":"lyricsView"},{"type":"time"},{"type":"controls"}]}""") as PlayerLayoutParseResult.Success
        assertEquals(listOf(LayoutNodeType.TIME, LayoutNodeType.CONTROLS), wide.root.children.map { it.type })
        val mini = parse(PlayerLayoutArea.ANDROID_MINI_PLAYER, """{"type":"row","children":[{"type":"miniLyric"},{"type":"time"},{"type":"controls"}]}""") as PlayerLayoutParseResult.Success
        assertTrue(mini.warnings.isEmpty())
        val bar = parse(PlayerLayoutArea.DESKTOP_PLAYER_BAR, """{"type":"row","children":[{"type":"lyricsView"},{"type":"controls"},{"type":"progress"}]}""") as PlayerLayoutParseResult.Success
        assertEquals(1, bar.warnings.size)
    }

    @Test
    fun `新增按钮需要显式写出，没写 buttons 时保持原来的按钮`() {
        val result = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"type":"column","children":[
                {"type":"controls"},{"type":"controls","buttons":["playMode"]},
                {"type":"actions"},{"type":"actions","buttons":["sleepTimer","comments","lyrics"]}
            ]}"""
        ) as PlayerLayoutParseResult.Success
        val (defaults, playMode, actions, extra) = result.root.children
        assertEquals(CONTROL_BUTTONS, defaults.buttons)
        assertEquals(listOf(CONTROL_PLAY_MODE), playMode.buttons)
        assertEquals(listOf("device", "queue", "share", "quality", "more"), actions.buttons)
        assertEquals(listOf("sleepTimer", "comments", "lyrics"), extra.buttons)
        assertTrue(result.warnings.isEmpty())

        val mini = parse(PlayerLayoutArea.ANDROID_MINI_PLAYER, """{"type":"row","children":[{"type":"controls","buttons":["playPause","playMode"]}]}""") as PlayerLayoutParseResult.Success
        assertEquals(listOf(CONTROL_PLAY_PAUSE), mini.root.children[0].buttons)
        assertEquals(1, mini.warnings.size)
    }

    @Test
    fun `播放器区域只认 player 绑定，页面不认`() {
        val result = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"type":"column","children":[
                {"type":"text","text":"${'$'}player.quality","visible":"${'$'}player.quality"},
                {"type":"text","text":"${'$'}player.mood"},
                {"type":"text","text":"${'$'}state.title"},
                {"type":"text","text":"${'$'}9.99"},
                {"type":"lyricsView","visible":"${'$'}state.show"},
                {"type":"controls","visible":"${'$'}player.isPodcast"},
                {"type":"controls","buttons":["playPause"]}
            ]}"""
        ) as PlayerLayoutParseResult.Success
        val children = result.root.children
        assertEquals(listOf("\$player.quality", "\$9.99", "", "", ""), children.map { it.text })
        assertEquals("\$player.quality", children[0].visible)
        assertNull(children[2].visible)
        assertEquals(3, result.warnings.size)

        val page = PlayerLayoutParser.parsePage(json("""{"type":"column","children":[{"type":"text","text":"a","visible":"${'$'}player.playing"}]}""")) as PlayerLayoutParseResult.Success
        assertNull(page.root.children.single().visible)
        assertEquals(1, page.warnings.size)
    }

    @Test
    fun `绑定状态替换文字并按 visible 隐藏节点`() {
        val state = PlayerBindingState(title = "歌", quality = "无损", playing = true, playMode = com.lin0721.linmusic.core.player.PlayMode.SINGLE_LOOP)
        val text = PlayerLayoutNode(LayoutNodeType.TEXT, text = "\$player.quality")
        assertEquals("无损", state.prepare(text)?.text)
        assertEquals("singleLoop", state.prepare(text.copy(text = "\$player.playMode"))?.text)
        assertEquals("固定", state.prepare(text.copy(text = "固定"))?.text)
        assertNull(state.prepare(PlayerLayoutNode(LayoutNodeType.LYRICS_VIEW, visible = "\$player.hasLyrics")))
        assertEquals(LayoutNodeType.COVER, state.prepare(PlayerLayoutNode(LayoutNodeType.COVER, visible = "\$player.playing"))?.type)
        assertNull(state.prepare(PlayerLayoutNode(LayoutNodeType.COVER, visible = "\$player.album")))
    }

    @Test
    fun `桌面播放栏可设背景，正在播放面板可用分页`() {
        val bar = parse(
            PlayerLayoutArea.DESKTOP_PLAYER_BAR,
            """{"frame":{"background":"pane"},"layout":{"type":"row","children":[{"type":"pager","children":[{"type":"cover"}]},{"type":"controls"},{"type":"progress"}]},
                "variants":[{"when":{"maxWidth":900},"layout":$validBar}]}"""
        ) as PlayerLayoutParseResult.Success
        assertEquals(FrameBackground.Fill(LayoutFill.Solid(LayoutColor.Token(PaletteToken.PANE))), bar.frame.background)
        assertEquals(1, bar.variants.size)
        assertEquals(1, bar.warnings.size)
        val nowPlaying = parse(
            PlayerLayoutArea.DESKTOP_NOW_PLAYING,
            """{"type":"pager","indicator":"bar","children":[{"type":"cover"},{"type":"songInfo"}]}"""
        ) as PlayerLayoutParseResult.Success
        assertEquals(LayoutNodeType.PAGER, nowPlaying.root.type)
        assertTrue(nowPlaying.warnings.isEmpty())
    }

    @Test
    fun `样式表按 class 合并，节点属性优先，继承与禁用字段`() {
        val result = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"styles":{
                "base":{"padding":8,"contentColor":"textTertiary"},
                "card":{"extends":"base","background":"cardSurface","shape":"rounded","type":"row","visible":"x"},
                "a":{"extends":"b"},"b":{"extends":"a"},
                "deep":{"extends":"d1"},"d1":{"extends":"d2"},"d2":{"extends":"d3"},"d3":{"extends":"d4"},"d4":{"extends":"base"}
            },"layout":{"type":"column","class":"card","padding":2,"children":[
                {"type":"controls","class":"a"},{"type":"spacer","class":"missing"},{"type":"spacer","class":"deep"}
            ]}}"""
        ) as PlayerLayoutParseResult.Success
        val root = result.root
        assertEquals(LayoutNodeType.COLUMN, root.type)
        assertEquals(LayoutPadding(2f, 2f, 2f, 2f), root.padding)
        assertEquals(LayoutColor.Token(PaletteToken.TEXT_TERTIARY), root.contentColor)
        assertEquals(LayoutFill.Solid(LayoutColor.Token(PaletteToken.CARD_SURFACE)), root.background)
        assertNull(root.visible)
        assertEquals(LayoutPadding.Zero, root.children[0].padding)
        // 样式 a、b 循环，deep 超过 4 层，card 写了禁用字段；引用的 a、missing、deep 都不可用
        assertEquals(7, result.warnings.size)
    }

    @Test
    fun `颜色、渐变、描边、阴影与对齐`() {
        val result = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"type":"column","children":[
                {"type":"text","text":"a","contentColor":"#4DAF7C","textAlign":"center","opacity":2,"elevation":40},
                {"type":"text","text":"b","contentColor":{"light":"#FF000000","dark":"#FFFFFFFF"},"background":{"gradient":["cover.base","pane"],"angle":-90}},
                {"type":"text","text":"c","contentColor":"#12","background":{"gradient":["pane"]},"border":{"width":20,"color":"cover.accent"}},
                {"type":"controls","variant":"plain"},
                {"type":"spacer","variant":"plain","border":{"width":1}}
            ]}"""
        ) as PlayerLayoutParseResult.Success
        val (a, b, c, controls, spacer) = result.root.children
        val green = androidx.compose.ui.graphics.Color(0xFF4DAF7C)
        assertEquals(LayoutColor.Fixed(green, green), a.contentColor)
        assertEquals(LayoutAlign.CENTER, a.textAlign)
        assertEquals(1f, a.opacity)
        assertEquals(24f, a.elevation)
        assertEquals(LayoutColor.Fixed(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.White), b.contentColor)
        assertEquals(LayoutFill.Gradient(listOf(LayoutColor.Cover(false), LayoutColor.Token(PaletteToken.PANE)), 270f), b.background)
        assertNull(c.contentColor)
        assertNull(c.background)
        assertEquals(LayoutBorder(8f, LayoutColor.Cover(true)), c.border)
        assertEquals(ControlVariant.PLAIN, controls.variant)
        assertEquals(ControlVariant.DEFAULT, spacer.variant)
        assertNull(spacer.border)
        assertEquals(3, result.warnings.size)
    }

    @Test
    fun `桌面开放时间与播放模式单键`() {
        val result = parse(
            PlayerLayoutArea.DESKTOP_PLAYER_BAR,
            """{"type":"row","children":[{"type":"time","format":"remaining"},{"type":"controls","buttons":["playPause","playMode"],"variant":"outlined"},{"type":"progress"}]}"""
        ) as PlayerLayoutParseResult.Success
        assertTrue(result.warnings.isEmpty())
        assertEquals(listOf(CONTROL_PLAY_PAUSE, CONTROL_PLAY_MODE), result.root.children[1].buttons)
        val nowPlaying = parse(PlayerLayoutArea.DESKTOP_NOW_PLAYING, """{"type":"column","children":[{"type":"time"},{"type":"controls"}]}""") as PlayerLayoutParseResult.Success
        assertEquals(CONTROL_BUTTONS, nowPlaying.root.children[1].buttons)
        assertTrue(nowPlaying.warnings.isEmpty())
    }

    @Test
    fun `动效预设与关键帧解析，超出范围收到边界内`() {
        val result = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"type":"column","children":[
                {"type":"cover","animation":"rotateWhilePlaying"},
                {"type":"cover","animation":{"preset":"pulse","period":99,"scale":2}},
                {"type":"cover","animation":{"preset":"songChange","effect":"spin"}},
                {"type":"cover","animation":"wobble"},
                {"type":"spacer","animation":{"keyframes":[{"at":0,"rotate":-20,"x":500},{"at":0.5,"alpha":0.5},{"at":1,"rotate":0}],
                    "duration":10,"easing":"easeOut","repeat":"reverse","trigger":"playing"}},
                {"type":"spacer","animation":{"keyframes":[{"at":0.5},{"at":0.2}]}},
                {"type":"spacer","animation":{"keyframes":[{"at":0}]}},
                {"type":"controls"}
            ]}"""
        ) as PlayerLayoutParseResult.Success
        val nodes = result.root.children
        assertEquals(LayoutAnimation.Preset(MotionPreset.ROTATE_WHILE_PLAYING, 20f, 1f), nodes[0].animation)
        assertEquals(LayoutAnimation.Preset(MotionPreset.PULSE, 10f, 1.2f), nodes[1].animation)
        assertEquals(SongChangeEffect.FADE, (nodes[2].animation as LayoutAnimation.Preset).effect)
        assertNull(nodes[3].animation)
        val keyframes = nodes[4].animation as LayoutAnimation.Keyframes
        assertEquals(listOf(MotionFrame(0f, rotate = -20f, x = 200f), MotionFrame(0.5f, rotate = -20f, alpha = 0.5f, x = 200f), MotionFrame(1f, rotate = 0f, alpha = 0.5f, x = 200f)), keyframes.frames)
        assertEquals(100, keyframes.durationMs)
        assertEquals(MotionEasing.EASE_OUT, keyframes.easing)
        assertEquals(MotionRepeat.REVERSE, keyframes.repeat)
        assertEquals(MotionTrigger.PLAYING, keyframes.trigger)
        assertEquals(-10f, keyframes.frames.sample(0.75f).rotate)
        assertNull(nodes[5].animation)
        assertNull(nodes[6].animation)
        assertEquals(4, result.warnings.size)
    }

    @Test
    fun `带动效的节点超过上限时多出的忽略`() {
        val many = (1..PlayerLayoutParser.MAX_ANIMATED + 2).joinToString(",") { """{"type":"spacer","animation":"pulse"}""" }
        val result = parse(PlayerLayoutArea.ANDROID_FULL_PLAYER, """{"type":"column","children":[$many,{"type":"controls"}]}""") as PlayerLayoutParseResult.Success
        assertEquals(PlayerLayoutParser.MAX_ANIMATED, result.root.children.count { it.animation != null })
        assertEquals(2, result.warnings.size)
    }

    @Test
    fun `手势动作按区域开放，页面不支持动效与手势`() {
        val full = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"type":"column","children":[
                {"type":"cover","onTap":"pagerNext","onDoubleTap":"toggleLike","onLongPress":"script:share-card"},
                {"type":"cover","onTap":"collapse","onDoubleTap":"toggleNowPlaying","onLongPress":"script:bad name"},
                {"type":"controls","onTap":"explode"}
            ]}"""
        ) as PlayerLayoutParseResult.Success
        val (first, second, controls) = full.root.children
        assertEquals(LayoutAction.Host(HostAction.PAGER_NEXT), first.onTap)
        assertEquals(LayoutAction.Host(HostAction.TOGGLE_LIKE), first.onDoubleTap)
        assertEquals(LayoutAction.Script("share-card"), first.onLongPress)
        assertEquals(LayoutAction.Host(HostAction.COLLAPSE), second.onTap)
        assertNull(second.onDoubleTap)
        assertNull(second.onLongPress)
        assertNull(controls.onTap)
        assertEquals(3, full.warnings.size)

        val wide = parse(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE, """{"type":"column","children":[{"type":"controls","onTap":"collapse"}]}""") as PlayerLayoutParseResult.Success
        assertNull(wide.root.children.single().onTap)
        val bar = parse(PlayerLayoutArea.DESKTOP_PLAYER_BAR, """{"type":"row","onDoubleTap":"toggleLyricsView","children":[{"type":"controls","onTap":"openLyrics"},{"type":"progress"}]}""") as PlayerLayoutParseResult.Success
        assertEquals(LayoutAction.Host(HostAction.TOGGLE_LYRICS_VIEW), bar.root.onDoubleTap)
        assertNull(bar.root.children[0].onTap)

        val page = PlayerLayoutParser.parsePage(json("""{"type":"column","animation":"pulse","onTap":"next","children":[]}""")) as PlayerLayoutParseResult.Success
        assertNull(page.root.animation)
        assertNull(page.root.onTap)
        assertEquals(2, page.warnings.size)
    }

    @Test
    fun `沙盒插件没声明 layoutActions 时去掉脚本动作`() {
        fun manifest(extra: String) = (PluginParser.parse(
            """{"format":2,"id":"com.example.gesture","name":"手势","version":"1",
                "contributes":{$extra"playerLayouts":{"android.miniPlayer":{"layout":{"type":"row","onTap":"script:hello","children":[{"type":"controls","onLongPress":"next"}]},
                "variants":[{"when":{"minWidth":1},"layout":{"type":"row","onTap":"script:hello","children":[{"type":"controls"}]}}]}}}}""",
            platform = PluginPlatform.ANDROID
        ) as PluginParseResult.Success).manifest
        val stripped = PlayerLayoutParser.load(manifest(""), PlayerLayoutArea.ANDROID_MINI_PLAYER) as PlayerLayoutParseResult.Success
        assertTrue(!stripped.spec.usesScript)
        assertEquals(LayoutAction.Host(HostAction.NEXT), stripped.root.children.single().onLongPress)
        assertTrue(stripped.warnings.single().contains("layoutActions"))

        val declared = manifest(""""layoutActions":true,""")
        assertTrue(declared.contributes.needsScript)
        val kept = PlayerLayoutParser.load(declared, PlayerLayoutArea.ANDROID_MINI_PLAYER) as PlayerLayoutParseResult.Success
        assertEquals(LayoutAction.Script("hello"), kept.root.onTap)
        assertEquals(LayoutAction.Script("hello"), kept.variants.single().root.onTap)
    }

    @Test
    fun `歌词页区域必须包含 lyricsView，支持自动隐藏与歌词设置`() {
        assertTrue((parse(PlayerLayoutArea.ANDROID_LYRICS, """{"type":"column","children":[{"type":"controls"}]}""") as PlayerLayoutParseResult.Failure).reason.contains("lyricsView"))
        val android = parse(
            PlayerLayoutArea.ANDROID_LYRICS,
            """{"type":"column","children":[
                {"type":"row","autoHide":true,"onTap":"closeLyrics","children":[{"type":"collapseButton"},{"type":"songInfo","weight":1}]},
                {"type":"lyricsView","weight":1,"autoHide":true},
                {"type":"actions","autoHide":true,"buttons":["lyricsSettings","queue"],"onLongPress":"openLyricsSettings"},
                {"type":"actions"},
                {"type":"controls","onTap":"openLyrics"}
            ]}"""
        ) as PlayerLayoutParseResult.Success
        val (header, lyrics, actions, defaults, controls) = android.root.children
        assertTrue(header.autoHide)
        assertEquals(LayoutAction.Host(HostAction.CLOSE_LYRICS), header.onTap)
        assertTrue(!lyrics.autoHide)
        assertEquals(listOf(LYRICS_SETTINGS, "queue"), actions.buttons)
        assertEquals(LayoutAction.Host(HostAction.OPEN_LYRICS_SETTINGS), actions.onLongPress)
        assertTrue(LYRICS_SETTINGS !in defaults.buttons)
        assertNull(controls.onTap)
        assertEquals(2, android.warnings.size)

        val desktop = parse(
            PlayerLayoutArea.DESKTOP_LYRICS_VIEW,
            """{"type":"box","children":[{"type":"lyricsView"},{"type":"actions"},{"type":"miniLyric"}]}"""
        ) as PlayerLayoutParseResult.Success
        assertEquals(listOf("fullscreen", "share"), desktop.root.children[1].buttons)
        assertEquals(1, desktop.warnings.size)
        assertTrue("android.lyrics" in PLAYER_LAYOUT_AREAS && "desktop.lyricsView" in PLAYER_LAYOUT_AREAS)
        val other = parse(PlayerLayoutArea.ANDROID_FULL_PLAYER, """{"type":"column","children":[{"type":"controls","onTap":"closeLyrics","autoHide":true}]}""") as PlayerLayoutParseResult.Success
        assertNull(other.root.children.single().onTap)
        assertTrue(other.root.children.single().autoHide)
    }

    @Test
    fun `变体里的组件也计入区域是否用到`() {
        val spec = (parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"layout":$minimalFull,"variants":[{"when":{"orientation":"portrait"},"layout":{"type":"column","children":[{"type":"lyricsCard"},{"type":"controls"}]}}]}"""
        ) as PlayerLayoutParseResult.Success).spec
        assertTrue(spec.contains(LayoutNodeType.LYRICS_CARD))
        assertTrue(!spec.root.contains(LayoutNodeType.LYRICS_CARD))
    }

    // 只提供布局的插件不运行脚本，运行时不会创建沙盒
    private object NoSandbox : ScriptSandboxFactory {
        override suspend fun create(name: String, host: ScriptHost, prelude: String): ScriptSandbox =
            error("布局插件不应创建沙盒")
    }

    private lateinit var root: File
    private lateinit var store: PluginStore
    private lateinit var repository: PluginRepository

    @Before
    fun setUp() {
        root = Files.createTempDirectory("player-layout").toFile()
        store = PluginStore(root)
        val api = PluginHostApi(store)
        repository = PluginRepository(store, PluginRuntime(NoSandbox, api), api)
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun `被隐藏的播放暂停键不算必需组件`() {
        fun mini(controls: String) = parse(PlayerLayoutArea.ANDROID_MINI_PLAYER, """{"type":"row","children":[$controls]}""")
        val hidden = listOf(
            """{"type":"controls","buttons":["playPause"],"opacity":0.1}""",
            """{"type":"controls","buttons":["playPause"],"visible":"${'$'}player.isPodcast"}""",
            """{"type":"controls","buttons":["playPause"],"width":4}""",
            """{"type":"controls","buttons":["playPause"],"animation":{"keyframes":[{"at":0},{"at":1,"alpha":0}]}}""",
            """{"type":"box","contentColor":"#10FFFFFF","children":[{"type":"controls","buttons":["playPause"]}]}"""
        )
        hidden.forEach { controls ->
            val result = mini(controls)
            assertTrue("应无效：$controls", result is PlayerLayoutParseResult.Failure && result.reason.contains("pager"))
        }
        // 切歌淡入停在最后一帧，自动隐藏由宿主控制，都照常算
        assertTrue(mini("""{"type":"controls","buttons":["playPause"],"animation":{"keyframes":[{"at":0,"alpha":0},{"at":1,"alpha":1}],"trigger":"songChange"}}""") is PlayerLayoutParseResult.Success)
        val inPager = """{"type":"column","children":[{"type":"pager","children":[{"type":"spacer"},{"type":"controls","buttons":["playPause"]}]}]}"""
        assertTrue(parse(PlayerLayoutArea.ANDROID_FULL_PLAYER, inPager) is PlayerLayoutParseResult.Failure)
    }

    @Test
    fun `一定看得见的收起按钮才不需要宿主补`() {
        fun root(collapse: String) =
            (parse(PlayerLayoutArea.ANDROID_LYRICS, """{"type":"column","children":[$collapse,{"type":"lyricsView"}]}""") as PlayerLayoutParseResult.Success).root
        val shows: (PlayerLayoutNode) -> Boolean = { it.type == LayoutNodeType.COLLAPSE_BUTTON }
        assertTrue(root("""{"type":"row","autoHide":true,"children":[{"type":"collapseButton"}]}""").reliablyShows(shows))
        assertTrue(!root("""{"type":"collapseButton","visible":"${'$'}player.isPodcast"}""").reliablyShows(shows))
        assertTrue(!root("""{"type":"collapseButton","opacity":0}""").reliablyShows(shows))
        assertTrue(!root("""{"type":"pager","children":[{"type":"collapseButton"}]}""").reliablyShows(shows))
    }

    @Test
    fun `同一棵布局树里只保留第一个 lyricsView`() {
        val result = parse(
            PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"type":"column","children":[{"type":"pager","children":[{"type":"lyricsView"},{"type":"lyricsView"}]},{"type":"controls","buttons":["playPause"]}]}"""
        ) as PlayerLayoutParseResult.Success
        assertEquals(1, result.root.children[0].children.size)
        assertTrue(result.warnings.any { it.contains("lyricsView 只能有一个") })
    }

    @Test
    fun `关键帧静止时停留的帧`() {
        fun keyframes(repeat: String, trigger: String) = LayoutMotionParser.parse(
            json("""{"keyframes":[{"at":0,"alpha":0},{"at":1,"alpha":1}],"repeat":"$repeat","trigger":"$trigger"}"""),
            mutableListOf()
        ) as LayoutAnimation.Keyframes
        assertEquals(1f, keyframes("loop", "songChange").restProgress)
        assertEquals(1f, keyframes("once", "always").restProgress)
        assertEquals(0f, keyframes("loop", "always").restProgress)
        assertEquals(listOf(0f, 1f), keyframes("once", "playing").restFrames.map { it.alpha })
    }

    private fun layoutPackage(id: String, layout: String): ByteArray {
        val manifest = """{"format":1,"id":"$id","name":"$id","version":"1",
            "contributes":{"playerLayouts":{"desktop.playerBar":"ui/bar.json"}}}"""
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            listOf(PluginPaths.MANIFEST to manifest, "ui/bar.json" to layout).forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun install(id: String, layout: String = validBar): StagedPlugin = runBlocking {
        val staged = (repository.stage(ByteArrayInputStream(layoutPackage(id, layout))) as PluginStageResult.Success).staged
        repository.install(staged)
        Thread.sleep(5)
        staged
    }

    private fun activeBar(): String? = repository.layouts.value.active[PlayerLayoutArea.DESKTOP_PLAYER_BAR]?.pluginId

    @Test
    fun `同一区域默认取最近启用的插件，可手动选择或改回内置布局`() = runBlocking {
        install("com.example.first")
        install("com.example.second")
        assertEquals("com.example.second", activeBar())
        assertEquals(2, repository.layouts.value.candidates[PlayerLayoutArea.DESKTOP_PLAYER_BAR]?.size)

        repository.setEnabled("com.example.first", false)
        repository.setEnabled("com.example.first", true)
        assertEquals("com.example.first", activeBar())

        repository.chooseLayout(PlayerLayoutArea.DESKTOP_PLAYER_BAR, "com.example.second")
        assertEquals("com.example.second", activeBar())
        repository.chooseLayout(PlayerLayoutArea.DESKTOP_PLAYER_BAR, LAYOUT_CHOICE_DEFAULT)
        assertNull(activeBar())
        repository.chooseLayout(PlayerLayoutArea.DESKTOP_PLAYER_BAR, null)
        assertEquals("com.example.first", activeBar())

        repository.setEnabled("com.example.first", false)
        repository.setEnabled("com.example.second", false)
        assertNull(activeBar())
    }

    @Test
    fun `选中的插件被删除后回到最近启用的插件`() = runBlocking {
        install("com.example.first")
        install("com.example.second")
        repository.chooseLayout(PlayerLayoutArea.DESKTOP_PLAYER_BAR, "com.example.first")
        repository.delete("com.example.first")
        assertEquals("com.example.second", activeBar())
    }

    @Test
    fun `无效布局导入时提示并且不生效`() {
        val staged = install("com.example.broken", """{"type":"row","children":[{"type":"cover"}]}""")
        assertTrue(staged.warnings.any { it.contains("布局无效") && it.contains("将使用默认布局") })
        assertNull(activeBar())
        assertTrue(repository.layouts.value.candidates[PlayerLayoutArea.DESKTOP_PLAYER_BAR].isNullOrEmpty())
    }

    @Test
    fun `marquee 只对文字与单行歌词生效`() {
        val result = parse(
            PlayerLayoutArea.ANDROID_MINI_PLAYER,
            """{"type":"row","children":[{"type":"miniLyric","marquee":true},{"type":"text","text":"a","marquee":true},{"type":"songTitle","marquee":true},{"type":"controls"}]}"""
        ) as PlayerLayoutParseResult.Success
        assertEquals(listOf(true, true, false, false), result.root.children.map { it.marquee })
    }

    @Test
    fun `内联布局与文件布局都能读取`() {
        val manifest = (PluginParser.parse(
            """{"format":1,"id":"com.example.inline","name":"内联","version":"1",
                "contributes":{"playerLayouts":{"desktop.nowPlaying":{"type":"column","children":[{"type":"cover"},{"type":"songInfo"}]}}}}"""
        ) as PluginParseResult.Success).manifest
        val result = PlayerLayoutParser.load(manifest, PlayerLayoutArea.DESKTOP_NOW_PLAYING) as PlayerLayoutParseResult.Success
        assertEquals(2, result.root.children.size)
        assertTrue(PlayerLayoutParser.load(manifest, PlayerLayoutArea.DESKTOP_PLAYER_BAR) is PlayerLayoutParseResult.Failure)
    }

    private fun parseApi(area: PlayerLayoutArea, text: String, minor: Int) =
        PlayerLayoutParser.parse(area, json(text), minor) as PlayerLayoutParseResult.Success

    @Test
    fun `backdrop 在 1_12 起解析并收敛数值`() {
        val wrapped = parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"layout":{"type":"controls"},"frame":{"backdrop":{"type":"coverBlur","blur":999,"scale":0.2,"saturation":9,"dim":{"light":0.08,"dark":2},"drift":false}}}""", 12)
        val backdrop = wrapped.frame.backdrop!!
        assertEquals(150f, backdrop.blur, 0f)
        assertEquals(1f, backdrop.scale, 0f)
        assertEquals(3f, backdrop.saturation, 0f)
        assertEquals(0.08f, backdrop.dimLight, 0f)
        assertEquals(1f, backdrop.dimDark, 0f)
        assertEquals(false, backdrop.drift)
        assertTrue(wrapped.warnings.isEmpty())
    }

    @Test
    fun `backdrop 默认值数字 dim 与非法字段`() {
        val defaults = parseApi(PlayerLayoutArea.ANDROID_LYRICS, """{"layout":"host","frame":{"backdrop":{"type":"coverBlur"}}}""", 12)
        assertEquals(LayoutBackdrop(), defaults.frame.backdrop)
        val shared = parseApi(PlayerLayoutArea.ANDROID_LYRICS, """{"layout":"host","frame":{"backdrop":{"dim":0.5}}}""", 12).frame.backdrop!!
        assertEquals(0.5f, shared.dimLight, 0f)
        assertEquals(0.5f, shared.dimDark, 0f)
        val badField = parseApi(PlayerLayoutArea.ANDROID_LYRICS, """{"layout":"host","frame":{"backdrop":{"blur":"x","bogus":1}}}""", 12)
        assertEquals(LayoutBackdrop.DEFAULT_BLUR, badField.frame.backdrop!!.blur, 0f)
        assertEquals(2, badField.warnings.size)
        val badType = parseApi(PlayerLayoutArea.ANDROID_LYRICS, """{"layout":"host","frame":{"backdrop":{"type":"video"}}}""", 12)
        assertNull(badType.frame.backdrop)
        assertTrue(badType.warnings.any { it.contains("frame.backdrop") })
        val notObject = parseApi(PlayerLayoutArea.ANDROID_LYRICS, """{"layout":"host","frame":{"backdrop":true}}""", 12)
        assertNull(notObject.frame.backdrop)
        assertEquals(1, notObject.warnings.size)
    }

    @Test
    fun `1_12 以前的插件不识别新 frame 字段`() {
        val legacy = parseApi(PlayerLayoutArea.ANDROID_LYRICS,
            """{"layout":"host","frame":{"backdrop":{"type":"coverBlur"},"canvasCover":true,"lyricsStyle":{"fontScale":1.2}}}""", 11)
        assertEquals(PlayerLayoutFrame.Default, legacy.frame)
        assertEquals(3, legacy.warnings.size)
        assertTrue(legacy.warnings.all { it.contains("不支持 frame.") })
        val wide = parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE,
            """{"layout":"host","frame":{"lyricsPadding":[10,10],"lyricsMaxWidth":500,"backdrop":{}}}""", 11)
        assertEquals(PlayerLayoutFrame.Default, wide.frame)
        assertEquals(3, wide.warnings.size)
    }

    @Test
    fun `canvasCover 只接受布尔值`() {
        assertTrue(parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER, """{"layout":{"type":"controls"},"frame":{"canvasCover":true}}""", 12).frame.canvasCover)
        val invalid = parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE, """{"layout":"host","frame":{"canvasCover":"yes"}}""", 12)
        assertEquals(false, invalid.frame.canvasCover)
        assertEquals(1, invalid.warnings.size)
        // 迷你播放器没有画布
        val mini = parseApi(PlayerLayoutArea.ANDROID_MINI_PLAYER, """{"layout":{"type":"controls"},"frame":{"canvasCover":true}}""", 12)
        assertEquals(false, mini.frame.canvasCover)
        assertEquals(1, mini.warnings.size)
    }

    @Test
    fun `lyricsStyle 数值收敛与非法值回退`() {
        val style = parseApi(PlayerLayoutArea.ANDROID_LYRICS,
            """{"layout":"host","frame":{"lyricsStyle":{"fontScale":9,"align":"center","activeScale":0,"inactiveBlur":99,"lineSpacing":0.1}}}""", 12).frame.lyricsStyle!!
        assertEquals(1.6f, style.fontScale, 0f)
        assertEquals(LayoutAlign.CENTER, style.align)
        assertEquals(1f, style.activeScale!!, 0f)
        assertEquals(6f, style.inactiveBlur, 0f)
        assertEquals(0.8f, style.lineSpacing, 0f)
        val partial = parseApi(PlayerLayoutArea.ANDROID_LYRICS,
            """{"layout":"host","frame":{"lyricsStyle":{"align":"end","fontScale":"big","other":1,"activeScale":1.06}}}""", 12)
        val value = partial.frame.lyricsStyle!!
        assertNull(value.align)
        assertEquals(1f, value.fontScale, 0f)
        assertEquals(1.06f, value.activeScale!!, 0f)
        assertEquals(3, partial.warnings.size)
        assertNull(parseApi(PlayerLayoutArea.ANDROID_LYRICS, """{"layout":"host","frame":{"lyricsStyle":[]}}""", 12).frame.lyricsStyle)
        // 只有歌词页有这个字段
        val other = parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER, """{"layout":{"type":"controls"},"frame":{"lyricsStyle":{"fontScale":1.2}}}""", 12)
        assertNull(other.frame.lyricsStyle)
        assertEquals(1, other.warnings.size)
    }

    @Test
    fun `宽屏右栏留白与最大宽度`() {
        val frame = parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE,
            """{"layout":"host","frame":{"lyricsPadding":[-5,500],"lyricsMaxWidth":50,"cards":false}}""", 12).frame
        assertEquals(LayoutLyricsPadding(0f, 120f), frame.lyricsPadding)
        assertEquals(320f, frame.lyricsMaxWidth!!, 0f)
        assertEquals(false, frame.cards)
        assertEquals(1000f, parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE, """{"layout":"host","frame":{"lyricsMaxWidth":5000}}""", 12).frame.lyricsMaxWidth!!, 0f)
        for (bad in listOf("[1]", """[1,"a"]""", "[1,2,3]", "5")) {
            val result = parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE, """{"layout":"host","frame":{"lyricsPadding":$bad}}""", 12)
            assertNull(result.frame.lyricsPadding)
            assertEquals(1, result.warnings.size)
        }
        assertNull(parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE, """{"layout":"host","frame":{"lyricsMaxWidth":"wide"}}""", 12).frame.lyricsMaxWidth)
    }

    @Test
    fun `宽屏区域按 API 开放收起更多与来源组件`() {
        val tree = """{"type":"column","children":[{"type":"collapseButton"},{"type":"moreButton"},{"type":"sourceLabel"},{"type":"controls"}]}"""
        val modern = parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE, tree, 12)
        assertEquals(
            listOf(LayoutNodeType.COLLAPSE_BUTTON, LayoutNodeType.MORE_BUTTON, LayoutNodeType.SOURCE_LABEL, LayoutNodeType.CONTROLS),
            modern.root.children.map { it.type }
        )
        assertTrue(modern.warnings.isEmpty())
        val legacy = parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE, tree, 11)
        assertEquals(listOf(LayoutNodeType.CONTROLS), legacy.root.children.map { it.type })
        assertEquals(3, legacy.warnings.size)
        val header = parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER_WIDE, """{"layout":{"type":"controls"},"frame":{"header":"none"}}""", 11)
        assertEquals(LayoutHeader.NONE, header.frame.header)
    }

    @Test
    fun `cover glow 解析与收敛`() {
        val glow = parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER,
            """{"type":"column","children":[{"type":"cover","glow":{"color":"cover.accent","radius":500,"opacity":3,"offset":[-100,100]}},{"type":"controls"}]}""", 12)
            .root.children[0].glow!!
        assertEquals(LayoutColor.Cover(true), glow.color)
        assertEquals(64f, glow.radius, 0f)
        assertEquals(1f, glow.opacity, 0f)
        assertEquals(-48f, glow.offsetX, 0f)
        assertEquals(48f, glow.offsetY, 0f)
        val defaults = parseApi(PlayerLayoutArea.ANDROID_LYRICS,
            """{"type":"column","children":[{"type":"cover","glow":{}},{"type":"lyricsView"}]}""", 12).root.children[0].glow!!
        assertEquals(LayoutGlow(LayoutColor.Cover(false), 32f, 0.6f, 0f, 12f), defaults)
    }

    @Test
    fun `cover glow 非法值忽略且按 API 和区域门控`() {
        fun glowOf(area: PlayerLayoutArea, glow: String, minor: Int = 12): Pair<LayoutGlow?, List<String>> {
            val result = parseApi(area, """{"type":"column","children":[{"type":"cover","glow":$glow},{"type":"controls"}]}""", minor)
            return result.root.children[0].glow to result.warnings
        }
        for (bad in listOf("true", """{"radius":"big"}""", """{"opacity":"x"}""", "{\"offset\":[1]}", """{"offset":[1,"a"]}""", """{"color":"nonsense"}""")) {
            val (glow, warnings) = glowOf(PlayerLayoutArea.ANDROID_FULL_PLAYER, bad)
            assertNull(bad, glow)
            assertEquals(bad, 1, warnings.size)
        }
        val (old, oldWarnings) = glowOf(PlayerLayoutArea.ANDROID_FULL_PLAYER, "{}", 11)
        assertNull(old)
        assertTrue(oldWarnings.isEmpty())
        val (mini, miniWarnings) = glowOf(PlayerLayoutArea.ANDROID_MINI_PLAYER, "{}")
        assertNull(mini)
        assertEquals(1, miniWarnings.size)
    }

    @Test
    fun `cover paletteN 颜色表达式仅 1_12 起可用`() {
        for (index in 0..4) {
            val mix = LayoutStyleParser.color(json("""{"mix":["cover.palette$index","#FFFFFF"],"amount":0.2}""")) as LayoutColor.Mix
            assertEquals(LayoutColor.CoverPalette(index), mix.from)
        }
        assertNull(LayoutStyleParser.color(kotlinx.serialization.json.JsonPrimitive("cover.palette5")))
        assertNull(LayoutStyleParser.color(kotlinx.serialization.json.JsonPrimitive("cover.palette0"), palette = false))
        assertNull(LayoutStyleParser.color(json("""{"adjust":"cover.palette1","hue":10}"""), palette = false))
        assertTrue(LayoutStyleParser.fill(json("""{"gradient":["cover.palette0","cover.palette1"]}""")) is LayoutFill.Gradient)
        assertNull(LayoutStyleParser.fill(json("""{"gradient":["cover.palette0","cover.base"]}"""), palette = false))
        val tree = """{"type":"column","background":"cover.palette2","children":[{"type":"controls"}]}"""
        assertEquals(LayoutFill.Solid(LayoutColor.CoverPalette(2)), parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER, tree, 12).root.background)
        val legacy = parseApi(PlayerLayoutArea.ANDROID_FULL_PLAYER, tree, 11)
        assertNull(legacy.root.background)
        assertTrue(legacy.warnings.any { it.contains("background") })
        val frame = parseApi(PlayerLayoutArea.ANDROID_LYRICS, """{"layout":"host","frame":{"sungColor":"cover.palette0","canvasColors":{"a":"cover.palette4"}}}""", 12).frame
        assertEquals(LayoutColor.CoverPalette(0), frame.sungColor)
        assertEquals(LayoutColor.CoverPalette(4), frame.canvasColors["a"])
        assertNull(parseApi(PlayerLayoutArea.ANDROID_LYRICS, """{"layout":"host","frame":{"sungColor":"cover.palette0"}}""", 11).frame.sungColor)
    }

    @Test
    fun `load 按 apiVersion 门控扩展字段`() {
        val folder = Files.createTempDirectory("extended-plugin").toFile()
        try {
            fun loaded(apiVersion: String): PlayerLayoutParseResult.Success {
                val manifest = (PluginParser.parse(
                    """{"format":2,"id":"com.example.ext","name":"扩展","version":"1","apiVersion":"$apiVersion",
                        "contributes":{"playerLayouts":{"android.lyrics":{"layout":"host","frame":{"lyricsStyle":{"fontScale":1.2}}}}}}""",
                    folder, PluginPlatform.ANDROID
                ) as PluginParseResult.Success).manifest
                return PlayerLayoutParser.load(manifest, PlayerLayoutArea.ANDROID_LYRICS) as PlayerLayoutParseResult.Success
            }
            val modern = loaded("1.12")
            assertTrue(modern.extendedApi)
            assertEquals(1.2f, modern.frame.lyricsStyle!!.fontScale, 0f)
            assertTrue(modern.spec.extendedApi)
            val legacy = loaded("1.11")
            assertEquals(false, legacy.extendedApi)
            assertNull(legacy.frame.lyricsStyle)
        } finally { folder.deleteRecursively() }
    }

    @Test
    fun `自定义背景判定包含画布与原生模糊封面`() {
        val root = PlayerLayoutNode(LayoutNodeType.BOX)
        assertEquals(false, PlayerLayoutSpec(root).hasCustomBackdrop)
        assertTrue(PlayerLayoutSpec(root, canvasScript = "x").hasCustomBackdrop)
        assertTrue(PlayerLayoutSpec(root, PlayerLayoutFrame(backdrop = LayoutBackdrop())).hasCustomBackdrop)
    }

    @Test
    fun `桌面歌词页 1_13 放行 backdrop 与 lyricsStyle，1_12 忽略并提示`() {
        val raw = """{"layout":{"type":"lyricsView"},"frame":{"backdrop":{"type":"coverBlur","blur":80,"scale":1.4},"lyricsStyle":{"fontScale":1.15,"align":"start","activeScale":1.06,"inactiveBlur":2,"lineSpacing":1.2}}}"""
        val modern = parseApi(PlayerLayoutArea.DESKTOP_LYRICS_VIEW, raw, 13)
        assertTrue(modern.warnings.isEmpty())
        assertEquals(80f, modern.frame.backdrop!!.blur, 0f)
        assertEquals(1.4f, modern.frame.backdrop!!.scale, 0f)
        assertEquals(1.15f, modern.frame.lyricsStyle!!.fontScale, 0f)
        assertEquals(LayoutAlign.START, modern.frame.lyricsStyle!!.align)
        assertEquals(1.06f, modern.frame.lyricsStyle!!.activeScale!!, 0f)
        assertEquals(2f, modern.frame.lyricsStyle!!.inactiveBlur, 0f)
        assertEquals(1.2f, modern.frame.lyricsStyle!!.lineSpacing, 0f)

        val legacy = parseApi(PlayerLayoutArea.DESKTOP_LYRICS_VIEW, raw, 12)
        assertNull(legacy.frame.backdrop)
        assertNull(legacy.frame.lyricsStyle)
        assertTrue(legacy.warnings.any { it.contains("不支持 frame.backdrop") })
        assertTrue(legacy.warnings.any { it.contains("不支持 frame.lyricsStyle") })
    }

    @Test
    fun `桌面歌词页 backdrop 与 lyricsStyle 非法值忽略并提示`() {
        val result = parseApi(
            PlayerLayoutArea.DESKTOP_LYRICS_VIEW,
            """{"layout":{"type":"lyricsView"},"frame":{"backdrop":{"type":"unknown"},"lyricsStyle":{"align":"end","fontScale":"big"}}}""",
            13
        )
        assertNull(result.frame.backdrop)
        assertTrue(result.warnings.any { it.contains("frame.backdrop") })
        assertTrue(result.warnings.any { it.contains("lyricsStyle.align") })
        assertTrue(result.warnings.any { it.contains("lyricsStyle.fontScale") })
    }

    @Test
    fun `桌面歌词页 glow 对 1_13 有效，1_12 忽略并提示`() {
        val raw = """{"type":"column","children":[{"type":"cover","glow":{"color":"cover.base","radius":24,"opacity":0.5,"offset":[0,8]}},{"type":"lyricsView"}]}"""
        val modern = parseApi(PlayerLayoutArea.DESKTOP_LYRICS_VIEW, raw, 13)
        assertTrue(modern.warnings.isEmpty())
        assertEquals(LayoutGlow(LayoutColor.Cover(false), 24f, 0.5f, 0f, 8f), modern.root.children[0].glow)

        val legacy = parseApi(PlayerLayoutArea.DESKTOP_LYRICS_VIEW, raw, 12)
        assertNull(legacy.root.children[0].glow)
        assertTrue(legacy.warnings.any { it.contains("不支持 glow") })
    }

    @Test
    fun `visible 支持感叹号取反且非法写法被忽略`() {
        val parsed = parseApi(
            PlayerLayoutArea.DESKTOP_LYRICS_VIEW,
            """{"type":"column","children":[{"type":"cover","visible":"!${'$'}player.hasLyrics"},{"type":"lyricsView"}]}""",
            13
        )
        assertTrue(parsed.warnings.isEmpty())
        val coverNode = parsed.root.children[0]
        assertEquals("!${'$'}player.hasLyrics", coverNode.visible)
        assertEquals(false, parsed.root.reliablyShows { it.type == LayoutNodeType.COVER })
        assertTrue(PlayerBindingState(hasLyrics = false).prepare(coverNode) != null)
        assertNull(PlayerBindingState(hasLyrics = true).prepare(coverNode))

        for (bad in listOf("!${'$'}player.unknown", "!!${'$'}player.hasLyrics", "! ${'$'}player.hasLyrics", "!")) {
            val badResult = parseApi(
                PlayerLayoutArea.DESKTOP_LYRICS_VIEW,
                """{"type":"column","children":[{"type":"cover","visible":"$bad"},{"type":"lyricsView"}]}""",
                13
            )
            assertNull(bad, badResult.root.children[0].visible)
            assertEquals(bad, 1, badResult.warnings.size)
        }

        val textResult = parseApi(
            PlayerLayoutArea.DESKTOP_LYRICS_VIEW,
            """{"type":"column","children":[{"type":"text","text":"!${'$'}player.title"},{"type":"lyricsView"}]}""",
            13
        )
        assertEquals("!${'$'}player.title", PlayerBindingState(title = "Song").prepare(textResult.root.children[0])?.text)
    }

    @Test
    fun `桌面歌词页 actions 支持显式写出 volume，默认不含 volume`() {
        val explicit = parseApi(
            PlayerLayoutArea.DESKTOP_LYRICS_VIEW,
            """{"type":"column","children":[{"type":"actions","buttons":["volume","fullscreen"]},{"type":"lyricsView"}]}""",
            13
        )
        assertTrue(explicit.warnings.isEmpty())
        assertEquals(listOf("volume", "fullscreen"), explicit.root.children[0].buttons)

        val defaults = parseApi(
            PlayerLayoutArea.DESKTOP_LYRICS_VIEW,
            """{"type":"column","children":[{"type":"actions"},{"type":"lyricsView"}]}""",
            13
        )
        assertTrue(defaults.warnings.isEmpty())
        assertEquals(listOf("fullscreen", "share"), defaults.root.children[0].buttons)
    }
}
