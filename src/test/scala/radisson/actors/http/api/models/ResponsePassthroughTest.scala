package radisson.actors.http.api.models

import io.circe.parser._
import io.circe.syntax._
import io.circe.{Json, Printer}
import munit.FunSuite
import radisson.util.FieldDropDetector

class ResponsePassthroughTest extends FunSuite {

  private val jsonPrinter = Printer.noSpaces.copy(dropNullValues = true)

  // Shape of a llama.cpp non-streaming response, including its non-standard
  // top-level `timings` object.
  private val responseJson = """{
    "choices": [{
      "finish_reason": "length", "index": 0,
      "message": {"role": "assistant", "content": "", "reasoning_content": "The user"},
      "choice_extra": 1
    }],
    "created": 1797577845, "model": "m", "system_fingerprint": "b13024",
    "object": "chat.completion",
    "usage": {"completion_tokens": 5, "prompt_tokens": 24, "total_tokens": 29,
              "prompt_tokens_details": {"cached_tokens": 13}},
    "id": "chatcmpl-1",
    "timings": {"cache_n": 13, "prompt_n": 11, "prompt_ms": 150.04,
                "predicted_n": 5, "predicted_per_second": 28.45}
  }"""

  // Final llama.cpp streaming chunk: usage plus `timings`, no choices.
  private val finalChunkJson = """{
    "id": "chatcmpl-2", "object": "chat.completion.chunk", "created": 1,
    "model": "m", "choices": [],
    "usage": {"prompt_tokens": 24, "completion_tokens": 3, "total_tokens": 27},
    "timings": {"prompt_n": 4, "predicted_n": 3, "predicted_ms": 90.5}
  }"""

  private val deltaChunkJson = """{
    "id": "chatcmpl-2", "object": "chat.completion.chunk", "created": 1,
    "model": "m",
    "choices": [{"index": 0, "finish_reason": null,
                 "delta": {"reasoning_content": "hm", "delta_extra": "x"},
                 "choice_extra": true}]
  }"""

  private def roundTrip[T: io.circe.Codec.AsObject](raw: String): Unit = {
    val original = parse(raw).toOption.get
    val value = decode[T](raw).fold(e => fail(e.toString), identity)
    assertEquals(
      FieldDropDetector.findDroppedFields(original, value.asJson),
      Set.empty[String]
    )
    assertEquals(
      parse(value.asJson.printWith(jsonPrinter)).toOption.get,
      original.deepDropNullValues
    )
  }

  test("non-streaming response keeps timings and unknown choice fields") {
    roundTrip[ChatCompletionResponse](responseJson)
    val r = decode[ChatCompletionResponse](responseJson).toOption.get
    assertEquals(r.usage.prompt_tokens, 24)
    assertEquals(r.passthrough.keys.toList, List("timings"))
  }

  test("final streaming chunk keeps timings") {
    roundTrip[ChatCompletionChunk](finalChunkJson)
    val c = decode[ChatCompletionChunk](finalChunkJson).toOption.get
    assertEquals(
      c.asJson.hcursor.downField("timings").downField("predicted_n").as[Int],
      Right(3)
    )
  }

  test("unknown choice and delta fields survive in streaming chunks") {
    roundTrip[ChatCompletionChunk](deltaChunkJson)
    val c = decode[ChatCompletionChunk](deltaChunkJson).toOption.get
    assertEquals(c.choices.head.delta.reasoning_content, Some("hm"))
    assertEquals(
      c.choices.head.delta.passthrough("delta_extra"),
      Some(Json.fromString("x"))
    )
  }
}
