package ai.openspace.backgroundupload

import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

// The HTTP client and the library-wide transmission gate. The simple and
// chunked workers share them. Thus "requests transmitting at one time" means
// one thing across all uploads.

// Max total time for a single request to complete
// This is 24hrs so plenty of time for large uploads
// Worst case is the time maxes out and the upload gets restarted.
// Not using unlimited time to prevent unexpected behaviors.
private const val REQUEST_TIMEOUT = 24L
private val REQUEST_TIMEOUT_UNIT = TimeUnit.HOURS

// OkHttp's 10s read/write default fails a part a slow link is still draining.
// Ten minutes of silence still ends a dead socket long before the call timeout.
private const val SOCKET_TIMEOUT = 10L
private val SOCKET_TIMEOUT_UNIT = TimeUnit.MINUTES

// The number of requests transmitting at one time across ALL uploads, chunked
// parts included. This is the library-wide cap of 3, with 1 of those slots kept
// for high priority, so normal requests send at most 2 at a time. Every request,
// a simple upload or a chunked part, must pass this semaphore. Thus on
// Android the cap is hard. A semaphore controls this, not OkHttp's connection
// limits, because those limits add a delay between requests.
internal const val MAX_TRANSFER_CONCURRENCY = 3

// The slots of that cap that only a high-priority request may use. A small
// request, such as a session's JSON, then never waits behind a backlog of
// file parts.
internal const val HIGH_PRIORITY_RESERVED = 1

/**
 * The library-wide cap of [total] requests transmitting at one time, with
 * [reserved] of them kept for high-priority requests. A normal request takes
 * a lane permit, then a slot, so normal requests hold at most total -
 * reserved slots. A high-priority request takes any free slot.
 */
internal class TransferGate(total: Int, reserved: Int) {
  private val slots = Semaphore(total)
  private val normalLane = Semaphore(total - reserved)

  val availableSlots: Int
    get() = slots.availablePermits

  suspend fun <T> withPermit(highPriority: Boolean, block: suspend () -> T): T =
    if (highPriority) {
      slots.withPermit { block() }
    } else {
      normalLane.withPermit { slots.withPermit { block() } }
    }
}

internal val transferGate = TransferGate(MAX_TRANSFER_CONCURRENCY, HIGH_PRIORITY_RESERVED)

// Use Okhttp as it provides the most standard behaviors even though it's not coroutine friendly
internal val uploadHttpClient = OkHttpClient.Builder()
  .callTimeout(REQUEST_TIMEOUT, REQUEST_TIMEOUT_UNIT)
  .readTimeout(SOCKET_TIMEOUT, SOCKET_TIMEOUT_UNIT)
  .writeTimeout(SOCKET_TIMEOUT, SOCKET_TIMEOUT_UNIT)
  .build()
