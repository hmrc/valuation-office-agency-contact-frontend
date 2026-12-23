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

import play.api.data.Form
import play.api.Configuration
import play.api.mvc.AnyContentAsEmpty
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.vo.contact.frontend.connectors.DataCacheConnector
import uk.gov.hmrc.vo.contact.frontend.controllers.actions.DataRetrievalAction
import uk.gov.hmrc.vo.contact.frontend.forms.EnquiryCategoryForm
import uk.gov.hmrc.vo.contact.frontend.utils.MessageControllerComponentsHelpers
import uk.gov.hmrc.vo.contact.frontend.views.html
import uk.gov.hmrc.vo.contact.frontend.views.html.contactReason as contact_reason
import uk.gov.hmrc.vo.service.connectors.AuditService

class ApplicationControllerSpec extends ControllerSpecBase:

  def appController: Application = inject[Application]

  def contactReason: html.contactReason = inject[contact_reason]

  private def applicationWith(configuration: Configuration): Application =
    Application(
      messagesApi,
      contactReason,
      inject[LanguageSwitchController],
      inject[DataRetrievalAction],
      inject[DataCacheConnector],
      inject[AuditService],
      configuration,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  val testRequest: FakeRequest[AnyContentAsEmpty.type] = FakeRequest("GET", "/").withHeaders(("X-Session-ID", "id"))

  def viewAsString(form: Form[String] = EnquiryCategoryForm.form): String = contactReason(form)(using testRequest, messages).toString

  "Application Controller" should {

    "return OK and the correct view for a GET" in {
      val result = appController.start()(testRequest)

      status(result) shouldBe OK
    }

    "return OK and the correct view for a GET1" in {
      val result = appController.logout()(testRequest)

      status(result) shouldBe SEE_OTHER
    }

    "redirect to the configured start page for English" in {
      val app    = applicationWith(Configuration.from(Map("govukStartPage" -> "/english-start")))
      val result = app.start()(testRequest)

      redirectLocation(result) shouldBe Some("/english-start")
    }

    "redirect to the configured start page for Welsh" in {
      val app     = applicationWith(Configuration.from(Map("govukStartPageWelsh" -> "/welsh-start")))
      val request = testRequest.withHeaders("Accept-Language" -> "cy")
      val result  = app.start()(request)

      redirectLocation(result) shouldBe Some("/welsh-start")
    }

    "return OK and the correct welsh view for a GET" in {
      val result = appController.startWelsh()(testRequest)

      status(result) shouldBe SEE_OTHER
    }

    "return the contact reason controller url" in {
      appController.createRefererURL() shouldBe
        uk.gov.hmrc.vo.contact.frontend.controllers.routes.ContactReasonController.onPageLoad.url
    }
  }
