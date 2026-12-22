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

import play.api.http.Status.{ACCEPTED, BAD_REQUEST, OK}
import play.api.i18n.{DefaultMessagesApi, Lang, Messages, MessagesImpl}
import play.api.libs.json.{JsValue, Json}
import play.api.test.FakeRequest
import play.api.test.Helpers.POST
import uk.gov.hmrc.vo.contact.frontend.identifiers.ExistingEnquiryCategoryId
import uk.gov.hmrc.vo.contact.frontend.models.requests.DataRequest
import uk.gov.hmrc.vo.contact.frontend.models.{CacheMap, Contact, ContactDetails, PropertyAddress}
import uk.gov.hmrc.vo.contact.frontend.utils.UserAnswers
import uk.gov.hmrc.vo.unit.test.BaseAppSpec

/**
  * @author Yuriy Tumakha
  */
class EmailConnectorSpec extends BaseAppSpec:

  private val contactDetails  = ContactDetails("first", "email", "contactNumber")
  private val propertyAddress = PropertyAddress("a", Some("b"), "c", Some("d"), "e")
  private val contact         = Contact(contactDetails, propertyAddress, "council_tax", "council_tax_band", "msg")

  private val messagesMap: Map[String, Map[String, String]] =
    Map(
      "en" -> Map(
        "enquiryCategory.council_tax"            -> "CT",
        "councilTaxSubcategory.council_tax_band" -> "TB",
        "existing.enquiry"                       -> "Existing enquiry",
        "confirmation.new.p1"                    -> "New next step",
        "confirmation.existing.p1"               -> "Existing next step 1",
        "confirmation.existing.p2"               -> "Existing next step 2"
      ),
      "cy" -> Map(
        "enquiryCategory.council_tax"            -> "CT cy",
        "councilTaxSubcategory.council_tax_band" -> "TB cy",
        "existing.enquiry"                       -> "Existing enquiry cy",
        "confirmation.new.p1"                    -> "New next step cy",
        "confirmation.existing.p1"               -> "Existing next step 1 cy",
        "confirmation.existing.p2"               -> "Existing next step 2 cy"
      )
    )

  private val msgApi = DefaultMessagesApi(messages = messagesMap)

  implicit val request: DataRequest[?] = DataRequest(FakeRequest(), "sessionId", UserAnswers(CacheMap("id", Map())))

  "EmailConnector" should {
    "send enquiry confirmation" in {
      val body                        = Json.parse("{}")
      val emailConnector              = EmailConnector(servicesConfig, httpClientMock(method = POST, responseBody = body, responseStatus = ACCEPTED))
      implicit val messages: Messages = msgApi.preferred(Seq(Lang("en")))

      val response = emailConnector.sendEnquiryConfirmation(contact).futureValue
      response.status shouldBe ACCEPTED
      response.json   shouldBe body
    }

    "accept an OK response" in {
      val body           = Json.parse("{}")
      val emailConnector = EmailConnector(servicesConfig, httpClientMock(method = POST, responseBody = body, responseStatus = OK))

      given Messages = msgApi.preferred(Seq(Lang("en")))

      val response = emailConnector.sendEnquiryConfirmation(contact).futureValue
      response.status shouldBe OK
      response.json   shouldBe body
    }

    "send a Welsh confirmation for an existing enquiry" in {
      val body           = Json.parse("{}")
      val emailConnector = EmailConnector(servicesConfig, httpClientMock(method = POST, responseBody = body, responseStatus = ACCEPTED))

      given messages: Messages = MessagesImpl(Lang("cy"), msgApi)

      val existingRequest = DataRequest(
        FakeRequest(),
        "sessionId",
        UserAnswers(CacheMap("id", Map(ExistingEnquiryCategoryId.toString -> Json.toJson("council_tax"))))
      )

      messages.lang.language shouldBe "cy"

      val response = emailConnector.sendEnquiryConfirmation(contact)(using existingRequest, messages, hc).futureValue

      response.status shouldBe ACCEPTED
      response.json   shouldBe body
    }

    "handle error response on send enquiry confirmation" in {
      val body           = Json.parse("""{"error":"Parameter missed"}""")
      val emailConnector = EmailConnector(servicesConfig, httpClientMock(method = POST, responseBody = body, responseStatus = BAD_REQUEST))

      given Messages = msgApi.preferred(Seq(Lang("en")))

      val response = emailConnector.sendEnquiryConfirmation(contact).futureValue
      response.status shouldBe BAD_REQUEST
      response.json   shouldBe body
    }
  }
