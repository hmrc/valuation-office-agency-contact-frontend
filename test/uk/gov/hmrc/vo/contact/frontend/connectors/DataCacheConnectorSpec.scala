/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.vo.contact.frontend.connectors

import play.api.libs.json.{Json, Reads, Writes}
import uk.gov.hmrc.vo.contact.frontend.models.CacheMap
import uk.gov.hmrc.vo.contact.frontend.repositories.SessionRepository
import uk.gov.hmrc.vo.unit.test.BaseSpec

import scala.concurrent.{ExecutionContext, Future}

class DataCacheConnectorSpec extends BaseSpec:

  private given ExecutionContext = ExecutionContext.global

  private val cacheId  = "cache-id"
  private val cacheKey = "items"

  "DataCacheConnectorImpl" should {
    "delegate cache operations to the session repository" in {
      val repository = mock[SessionRepository]
      val connector  = DataCacheConnectorImpl(repository)
      val cacheMap   = CacheMap(cacheId, Map(cacheKey -> Json.toJson(Seq("value"))))

      when(repository.save(any[String], any[String], any[String])(using any[Writes[String]])).thenReturn(Future.successful(cacheMap))
      connector.save(cacheId, cacheKey, "value").futureValue shouldBe cacheMap

      when(repository.remove(cacheId, cacheKey)).thenReturn(Future.successful(true))
      connector.remove(cacheId, cacheKey).futureValue shouldBe true

      when(repository.removeEntity(cacheId)).thenReturn(Future.successful(true))
      connector.clear(cacheId).futureValue shouldBe true

      when(repository.findEntity(cacheId)).thenReturn(Future.successful(Some(cacheMap)))
      connector.fetch(cacheId).futureValue shouldBe Some(cacheMap)

      when(repository.getEntity[String](any[String], any[String])(using any[Reads[String]])).thenReturn(Future.successful(Some("value")))
      connector.getEntry[String](cacheId, cacheKey).futureValue shouldBe Some("value")
    }

    "append to an existing collection and create a collection when it is missing" in {
      val repository = mock[SessionRepository]
      val connector  = DataCacheConnectorImpl(repository)
      val cacheMap   = CacheMap(cacheId, Map(cacheKey -> Json.toJson(Seq("first", "second"))))

      when(repository.getEntity[Seq[String]](any[String], any[String])(using any[Reads[Seq[String]]])).thenReturn(Future.successful(Some(Seq("first"))))
      when(repository.save(any[String], any[String], any[Seq[String]])(using any[Writes[Seq[String]]])).thenReturn(Future.successful(cacheMap))
      connector.addToCollection(cacheId, cacheKey, "second").futureValue shouldBe cacheMap

      val createdCacheMap = CacheMap(cacheId, Map(cacheKey -> Json.toJson(Seq("new"))))
      when(repository.getEntity[Seq[String]](any[String], any[String])(using any[Reads[Seq[String]]])).thenReturn(Future.successful(None))
      when(repository.save(any[String], any[String], any[Seq[String]])(using any[Writes[Seq[String]]])).thenReturn(Future.successful(createdCacheMap))
      connector.addToCollection(cacheId, cacheKey, "new").futureValue shouldBe createdCacheMap
    }

    "remove an item while retaining the collection" in {
      val repository = mock[SessionRepository]
      val connector  = DataCacheConnectorImpl(repository)
      val cacheMap   = CacheMap(cacheId, Map(cacheKey -> Json.toJson(Seq("first", "last"))))

      when(repository.getEntity[Seq[String]](
        any[String],
        any[String]
      )(using any[Reads[Seq[String]]])).thenReturn(Future.successful(Some(Seq("first", "remove", "last"))))
      when(repository.save(any[String], any[String], any[Seq[String]])(using any[Writes[Seq[String]]])).thenReturn(Future.successful(cacheMap))

      connector.removeFromCollection(cacheId, cacheKey, "remove").futureValue shouldBe cacheMap
    }

    "remove from a missing collection" in {
      val repository = mock[SessionRepository]
      val connector  = DataCacheConnectorImpl(repository)
      val cacheMap   = CacheMap(cacheId, Map.empty)

      when(repository.getEntity[Seq[String]](any[String], any[String])(using any[Reads[Seq[String]]])).thenReturn(Future.successful(None))
      when(repository.remove(cacheId, cacheKey)).thenReturn(Future.successful(true))
      when(repository.findEntity(cacheId)).thenReturn(Future.successful(Some(cacheMap)))

      connector.removeFromCollection(cacheId, cacheKey, "absent").futureValue shouldBe cacheMap
    }

    "remove a collection when its last item is removed" in {
      val repository = mock[SessionRepository]
      val connector  = DataCacheConnectorImpl(repository)
      val cacheMap   = CacheMap(cacheId, Map.empty)

      when(repository.getEntity[Seq[String]](any[String], any[String])(using any[Reads[Seq[String]]])).thenReturn(Future.successful(Some(Seq("only"))))
      when(repository.remove(cacheId, cacheKey)).thenReturn(Future.successful(true))
      when(repository.findEntity(cacheId)).thenReturn(Future.successful(Some(cacheMap)))

      connector.removeFromCollection(cacheId, cacheKey, "only").futureValue shouldBe cacheMap
      verify(repository).remove(cacheId, cacheKey)
    }

    "fail when the cache document is missing after its collection is removed" in {
      val repository = mock[SessionRepository]
      val connector  = DataCacheConnectorImpl(repository)

      when(repository.getEntity[Seq[String]](any[String], any[String])(using any[Reads[Seq[String]]])).thenReturn(Future.successful(Some(Seq("only"))))
      when(repository.remove(cacheId, cacheKey)).thenReturn(Future.successful(true))
      when(repository.findEntity(cacheId)).thenReturn(Future.successful(None))

      val exception = connector.removeFromCollection(cacheId, cacheKey, "only").failed.futureValue
      exception.getMessage shouldBe s"Couldn't find document with key $cacheId"
    }

    "replace an item at the requested index" in {
      val repository = mock[SessionRepository]
      val connector  = DataCacheConnectorImpl(repository)
      val cacheMap   = CacheMap(cacheId, Map(cacheKey -> Json.toJson(Seq("first", "replacement"))))

      when(repository.getEntity[Seq[String]](any[String], any[String])(using any[Reads[Seq[String]]])).thenReturn(Future.successful(Some(Seq("first", "last"))))
      when(repository.save(any[String], any[String], any[Seq[String]])(using any[Writes[Seq[String]]])).thenReturn(Future.successful(cacheMap))

      connector.replaceInCollection(cacheId, cacheKey, 1, "replacement").futureValue shouldBe cacheMap
    }

    "fail when replacing an item in a missing collection" in {
      val repository = mock[SessionRepository]
      val connector  = DataCacheConnectorImpl(repository)

      when(repository.getEntity[Seq[String]](any[String], any[String])(using any[Reads[Seq[String]]])).thenReturn(Future.successful(None))

      connector.replaceInCollection(cacheId, cacheKey, 0, "replacement").failed.futureValue shouldBe a[IndexOutOfBoundsException]
    }
  }
