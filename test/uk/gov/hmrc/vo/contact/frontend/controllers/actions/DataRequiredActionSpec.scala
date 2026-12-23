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

import play.api.test.Helpers.*
import uk.gov.hmrc.vo.contact.frontend.controllers.routes
import uk.gov.hmrc.vo.contact.frontend.models.CacheMap
import uk.gov.hmrc.vo.contact.frontend.models.requests.{DataRequest, OptionalDataRequest}
import uk.gov.hmrc.vo.contact.frontend.utils.UserAnswers
import uk.gov.hmrc.vo.unit.test.BaseAppSpec

import scala.concurrent.{ExecutionContext, Future}

class DataRequiredActionSpec extends BaseAppSpec:

  private class Harness() extends DataRequiredActionImpl(ExecutionContext.global):

    def callRefine[A](request: OptionalDataRequest[A]): Future[Either[play.api.mvc.Result, DataRequest[A]]] =
      refine(request)

  "Data Required Action" should {

    "redirect to the session expired page when there are no user answers" in {
      val action = Harness()

      whenReady(action.callRefine(OptionalDataRequest(getRequest, "id", None))) { result =>
        result.isLeft shouldBe true
        val redirect = result.swap.toOption.get
        redirect.header.status                  shouldBe SEE_OTHER
        redirect.header.headers.get("Location") shouldBe Some(routes.SessionExpiredController.onPageLoad.url)
      }
    }

    "add user answers to the refined request" in {
      val action      = Harness()
      val userAnswers = UserAnswers(CacheMap("id", Map.empty))

      whenReady(action.callRefine(OptionalDataRequest(getRequest, "id", Some(userAnswers)))) { result =>
        result.isRight shouldBe true
        val dataRequest = result.toOption.get
        dataRequest.sessionId   shouldBe "id"
        dataRequest.userAnswers shouldBe userAnswers
      }
    }
  }
