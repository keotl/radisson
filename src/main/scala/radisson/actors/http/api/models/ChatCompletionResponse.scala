package radisson.actors.http.api.models

import io.circe.derivation.Configuration
import io.circe.{Codec, JsonObject}
import radisson.util.PassthroughCodec

case class ChatCompletionResponse(
    id: String,
    `object`: String, // "chat.completion"
    created: Long, // Unix timestamp
    model: String,
    choices: List[Choice],
    usage: Usage,
    system_fingerprint: Option[String] = None,
    service_tier: Option[String] = None,
    // Fields not modelled above (e.g. llama.cpp's `timings`); kept so the
    // re-encoded response (traces) matches what the backend sent.
    passthrough: JsonObject = JsonObject.empty
)

object ChatCompletionResponse {
  private given Configuration = Configuration.default.withDefaults

  given Codec.AsObject[ChatCompletionResponse] = PassthroughCodec(
    Codec.AsObject.derivedConfigured[ChatCompletionResponse],
    _.passthrough,
    (r, extra) => r.copy(passthrough = extra)
  )
}
