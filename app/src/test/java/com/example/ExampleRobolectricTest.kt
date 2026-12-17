package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.GeminiAiTutorRepository
import com.example.data.ai.configureAppCheck
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("SakuraTalk", appName)
  }

  @Test
  fun `firebase ai logic config loads from google services`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val options = FirebaseOptions.fromResource(context)
    Assume.assumeNotNull("google-services.json is absent in CI export", options)
    assertTrue(!options?.apiKey.isNullOrBlank())
    assertTrue(!options?.applicationId.isNullOrBlank())
    assertTrue(!options?.projectId.isNullOrBlank())

    configureAppCheck(context, null)
    val aiRepo = GeminiAiTutorRepository()
    assertFalse(aiRepo.isDemoMode)
  }
}
