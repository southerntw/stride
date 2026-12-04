package com.southerntw.stride.workout

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechTest {
  @Test
  fun spokenDurationReadsNaturally() {
    assertEquals("1 minute", spokenDuration(60))
    assertEquals("5 minutes", spokenDuration(300))
    assertEquals("45 seconds", spokenDuration(45))
    assertEquals("1 minute 30 seconds", spokenDuration(90))
    assertEquals("2 minutes 1 second", spokenDuration(121))
  }

  @Test
  fun announcementsNameTheSegment() {
    assertEquals("Run for 1 minute", announcement(Segment(SegmentType.Run, 60_000, 0, 170)))
    assertEquals("Walk for 1 minute 30 seconds", announcement(Segment(SegmentType.Walk, 90_000, 0, null)))
    assertEquals("Warm up for 5 minutes", announcement(Segment(SegmentType.WarmUp, 300_000, -1, null)))
    assertEquals("Cool down for 3 minutes", announcement(Segment(SegmentType.CoolDown, 180_000, -1, null)))
  }
}
