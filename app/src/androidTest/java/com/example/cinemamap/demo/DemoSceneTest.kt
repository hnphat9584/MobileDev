package com.example.cinemamap.demo

import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.example.cinemamap.MainActivity
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Scripted demo-video scene. Runs only when `-e sceneId sNN` is passed (video/scripts/02-record.ps1);
 * a plain connectedDebugAndroidTest run skips it.
 */
@RunWith(AndroidJUnit4::class)
class DemoSceneTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    private fun shell(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command))
            .use { it.bufferedReader().readText() }

    @Test
    fun runScene() {
        val id = InstrumentationRegistry.getArguments().getString("sceneId")
        assumeTrue("demo scene runs only with -e sceneId", id != null)
        id!!
        val defaults = JSONObject(shell("cat /data/local/tmp/demo/tempo.json"))
        val scene = SceneScript.parse(id, shell("cat /data/local/tmp/demo/$id.json"), defaults)

        val device = UiDevice.getInstance(instrumentation)
        device.setOrientationNatural()
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        val probe = AppProbe(scenario)
        val recorder = ScreenRecorder()
        val runner = StepRunner(id, probe, device, recorder, scene.tempo)
        var failure: Throwable? = null
        try {
            // Fresh launch plays the entrance; wait for the camera to settle before anything.
            SystemClock.sleep(800)
            probe.waitStable(400, 6000)
            runner.fast = true
            scene.prep.forEach(runner::run)
            runner.fast = false
            probe.waitStable(300, 4000)
            runner.startSegment()
            runner.captionHold()
            scene.steps.forEach(runner::run)
            SystemClock.sleep((scene.tempo.ms("tailMs", 1200) * scene.tempo.speed).toLong())
        } catch (t: Throwable) {
            failure = t
        } finally {
            runCatching { recorder.stop() }
            runCatching { device.setOrientationNatural() }
            scenario.close()
        }
        Log.i(
            StepRunner.TAG,
            JSONObject().put("scene", id).put("done", true).put("ok", failure == null && runner.allOk)
                .put("expectOk", runner.expectOk).put("expectTotal", runner.expectTotal)
                .put("segments", JSONArray(runner.segments)).toString(),
        )
        failure?.let { throw it }
        check(runner.allOk) { "demo expectations failed for $id (${runner.expectOk}/${runner.expectTotal})" }
    }
}
