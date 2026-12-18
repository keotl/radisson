package radisson.actors.http.api.models

import io.circe.derivation.Configuration
import io.circe.{Codec, JsonObject}
import radisson.util.PassthroughCodec

// Streaming chunks are decoded and re-encoded on their way to the client, so
// every level that a backend may extend carries a `passthrough` map: fields not
// modelled here (e.g. llama.cpp's `timings` on the final chunk) reach the
// client unchanged instead of being silently dropped.

case class ChatCompletionChunk(
    id: String,
    `object`: String,
    created: Long,
    model: String,
    choices: List[ChunkChoice],
    system_fingerprint: Option[String] = None,
    service_tier: Option[String] = None,
    usage: Option[Usage] = None,
    passthrough: JsonObject = JsonObject.empty
)

object ChatCompletionChunk {
  private given Configuration = Configuration.default.withDefaults

  given Codec.AsObject[ChatCompletionChunk] = PassthroughCodec(
    Codec.AsObject.derivedConfigured[ChatCompletionChunk],
    _.passthrough,
    (c, extra) => c.copy(passthrough = extra)
  )
}

case class ChunkChoice(
    index: Int,
    delta: Delta,
    finish_reason: Option[String],
    logprobs: Option[LogProbs] = None,
    passthrough: JsonObject = JsonObject.empty
)

object ChunkChoice {
  private given Configuration = Configuration.default.withDefaults

  given Codec.AsObject[ChunkChoice] = PassthroughCodec(
    Codec.AsObject.derivedConfigured[ChunkChoice],
    _.passthrough,
    (c, extra) => c.copy(passthrough = extra)
  )
}

case class Delta(
    role: Option[String] = None,
    content: Option[String] = None,
    tool_calls: Option[List[ToolCall]] = None,
    reasoning_content: Option[String] = None,
    passthrough: JsonObject = JsonObject.empty
)

object Delta {
  private given Configuration = Configuration.default.withDefaults

  given Codec.AsObject[Delta] = PassthroughCodec(
    Codec.AsObject.derivedConfigured[Delta],
    _.passthrough,
    (d, extra) => d.copy(passthrough = extra)
  )
}
