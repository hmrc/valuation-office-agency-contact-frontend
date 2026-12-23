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

package uk.gov.hmrc.vo.contact.frontend.controllers.actions

import org.scalatest.RecoverMethods
import play.api.mvc.Request
import play.api.test.Helpers.*
import uk.gov.hmrc.http.SessionKeys
import uk.gov.hmrc.vo.contact.frontend.connectors.DataCacheConnector
import uk.gov.hmrc.vo.contact.frontend.models.CacheMap
import uk.gov.hmrc.vo.contact.frontend.models.requests.OptionalDataRequest
import uk.gov.hmrc.vo.unit.test.BaseAppSpec

import scala.concurrent.{ExecutionContext, Future}

class DataClearActionSpec extends BaseAppSpec with RecoverMethods:

  class Harness(dataCacheConnector: DataCacheConnector) extends DataClearActionImpl(dataCacheConnector, stubControllerComponents()):
    def callTransform[A](request: Request[A]): Future[OptionalDataRequest[A]] = transform(request)
    def callExecutionContext: ExecutionContext                                = executionContext

  "Data Clear Action" when {

    "provide its parser and execution context" should {
      "expose the default body parser and controller execution context" in {
        val action = Harness(mock[DataCacheConnector])

        action.parser               should not be null
        action.callExecutionContext should not be null
      }
    }

    "there is no session Id in the request" should {
      "throw an exception" in {
        val dataCacheConnector = mock[DataCacheConnector]
        val action             = Harness(dataCacheConnector)

        recoverToSucceededIf[IllegalStateException] {
          action.callTransform(getRequest)
        }
      }
    }

    "there is no data in the cache" should {
      "set userAnswers to 'None' in the request" in {
        val dataCacheConnector = mock[DataCacheConnector]
        when(dataCacheConnector.fetch(any)) `thenReturn` Future(None)
        val action             = Harness(dataCacheConnector)

        val futureResult = action.callTransform(getRequest.withSession(SessionKeys.sessionId -> "id"))

        whenReady(futureResult) { result =>
          result.userAnswers.isEmpty shouldBe true
        }
      }
    }

    "there is data in the cache" should {
      "set userAnswers to 'None' in the request" in {
        val dataCacheConnector = mock[DataCacheConnector]
        when(dataCacheConnector.fetch(any)) `thenReturn` Future(Some(CacheMap("id", Map())))
        val action             = Harness(dataCacheConnector)

        val futureResult = action.callTransform(getRequest.withSession(SessionKeys.sessionId -> "id"))

        whenReady(futureResult) { result =>
          result.userAnswers.isEmpty shouldBe true
        }
      }
    }

  }
