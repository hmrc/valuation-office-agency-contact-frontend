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

package uk.gov.hmrc.vo.contact.frontend.controllers

import jakarta.inject.Singleton
import play.api.test.Helpers.*
import uk.gov.hmrc.vo.contact.frontend.models.NormalMode
import uk.gov.hmrc.vo.contact.frontend.utils.MessageControllerComponentsHelpers
import uk.gov.hmrc.vo.contact.frontend.views.html.propertyPermanentChanges
import uk.gov.hmrc.vo.contact.frontend.views.html.propertyPermanentChanges as property_permanent_changes

@Singleton
class PropertyPermanentChangesControllerSpec extends ControllerSpecBase:

  def propertyPermanentChangesEnquiry: propertyPermanentChanges = inject[property_permanent_changes]

  def controller =
    PropertyPermanentChangesController(
      messagesApi,
      propertyPermanentChangesEnquiry,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  def viewAsString: String =
    propertyPermanentChangesEnquiry(NormalMode)(using getRequest, messages).toString()

  "Property Permanent Changes Controller" should {
    "return the correct view for a GET" in {
      val result = controller.onPageLoad()(getRequest)
      contentAsString(result) shouldBe propertyPermanentChangesEnquiry(NormalMode)(using getRequest, messages).toString
    }

    "return OK and the correct view for a GET" in {
      val result = controller.onPageLoad()(getRequest)

      status(result)          shouldBe OK
      contentAsString(result) shouldBe viewAsString
    }

    "provide the configured execution context" in {
      controller.given_ExecutionContext should not be null
    }

  }
