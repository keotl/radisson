package radisson.actors.completion

import io.circe.parser
import org.apache.pekko.stream.scaladsl.Flow
import radisson.actors.http.api.models.ChatCompletionChunk
import radisson.util.FieldDropDetector

object ChunkParser {
  // Every chunk is checked (not just the first): backends put extra fields on
  // later chunks too, e.g. llama.cpp's `timings` on the final one. The state
  // flips once a warning has been logged, so a stream warns at most once.
  def flow: Flow[String, ChatCompletionChunk, Any] =
    Flow[String]
      .statefulMap(() => false)(
        (warned, jsonStr) =>
          parser.parse(jsonStr) match {
            case Right(originalJson) =>
              originalJson.as[ChatCompletionChunk] match {
                case Right(chunk) =>
                  val nowWarned = warned || FieldDropDetector
                    .warnOnDroppedFields(
                      "ChatCompletionChunk",
                      originalJson,
                      chunk
                    )
                  (nowWarned, Some(chunk))
                case Left(_) => (warned, None)
              }
            case Left(_) => (warned, None)
          },
        _ => None
      )
      .collect { case Some(chunk) => chunk }
}
