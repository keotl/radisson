package radisson.actors.http.api.models

import io.circe.derivation.Configuration
import io.circe.{Codec, JsonObject}
import radisson.util.PassthroughCodec

case class Choice(
    index: Int,
    message: Message,
    finish_reason: Option[
      String
    ], // "stop", "length", "content_filter", "tool_calls"
    logprobs: Option[LogProbs] = None,
    // Fields not modelled above; kept unchanged.
    passthrough: JsonObject = JsonObject.empty
)

object Choice {
  private given Configuration = Configuration.default.withDefaults

  given Codec.AsObject[Choice] = PassthroughCodec(
    Codec.AsObject.derivedConfigured[Choice],
    _.passthrough,
    (c, extra) => c.copy(passthrough = extra)
  )
}
