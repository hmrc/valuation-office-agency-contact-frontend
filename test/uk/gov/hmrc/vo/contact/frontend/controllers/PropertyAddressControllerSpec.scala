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
import play.api.libs.json.Json
import play.api.mvc.Call
import play.api.test.Helpers.*
import uk.gov.hmrc.vo.contact.frontend.FakeNavigator
import uk.gov.hmrc.vo.contact.frontend.connectors.FakeDataCacheConnector
import uk.gov.hmrc.vo.contact.frontend.controllers.actions.*
import uk.gov.hmrc.vo.contact.frontend.forms.PropertyAddressForm.propertyAddressForm
import uk.gov.hmrc.vo.contact.frontend.identifiers.{ContactReasonId, PropertyAddressId}
import uk.gov.hmrc.vo.contact.frontend.models.{CacheMap, NormalMode, PropertyAddress}
import uk.gov.hmrc.vo.contact.frontend.utils.{MessageControllerComponentsHelpers, UserAnswers}
import uk.gov.hmrc.vo.contact.frontend.views.html
import uk.gov.hmrc.vo.contact.frontend.views.html.propertyAddress

class PropertyAddressControllerSpec extends ControllerSpecBase:

  def propertyAddress: html.propertyAddress = inject[propertyAddress]

  def onwardRoute: Call = routes.EnquiryCategoryController.onPageLoad(NormalMode)

  def controller(dataRetrievalAction: DataRetrievalAction = getEmptyCacheMap) =
    PropertyAddressController(
      messagesApi,
      FakeDataCacheConnector,
      FakeNavigator(desiredRoute = onwardRoute),
      dataRetrievalAction,
      DataRequiredActionImpl(ec),
      propertyAddress,
      MessageControllerComponentsHelpers.stubMessageControllerComponents
    )

  def viewAsString(form: Form[PropertyAddress] = propertyAddressForm): String =
    propertyAddress(form, NormalMode)(using getRequest, messages).toString

  "Property Address Controller" should {

    "return OK and the correct view for a GET" in {
      val result = controller().onPageLoad(NormalMode)(getRequest)

      status(result)          shouldBe OK
      contentAsString(result) shouldBe viewAsString()
    }

    "populate the view correctly on a GET when the question has previously been answered" in {
      val validData       = Map(PropertyAddressId.toString -> Json.toJson(PropertyAddress("value 1", Some("value 2"), "value 3", Some("value 4"), "AA1 1AA")))
      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad(NormalMode)(getRequest)

      contentAsString(result) shouldBe viewAsString(propertyAddressForm.fill(PropertyAddress("value 1", Some("value 2"), "value 3", Some("value 4"), "AA1 1AA")))
    }

    "redirect to the next page when valid data is submitted" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(
        ("addressLine1", "value 1"),
        ("addressLine2", "value 2"),
        ("town", "value 3"),
        ("county", "value 4"),
        ("postcode", "AA1 1AA")
      )

      val result = controller().onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(onwardRoute.url)
    }

    "return a Bad Request and errors when invalid data is submitted" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("value", "invalid value"))
      val boundForm   = propertyAddressForm.bind(Map("value" -> "invalid value"))

      val result = controller().onSubmit(NormalMode)(postRequest)

      status(result)          shouldBe BAD_REQUEST
      contentAsString(result) shouldBe viewAsString(boundForm)
    }

    "redirect to Session Expired for a GET if no existing data is found" in {
      val result = controller(dontGetAnyData).onPageLoad(NormalMode)(getRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routes.SessionExpiredController.onPageLoad.url)
    }

    "redirect to Session Expired for a POST if no existing data is found" in {
      val postRequest = getRequest.withFormUrlEncodedBody(
        ("addressLine1", "value 1"),
        ("addressLine2", "value 2"),
        ("town", "value 3"),
        ("county", "value 4"),
        ("postcode", "value 5")
      )
      val result      = controller(dontGetAnyData).onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(routes.SessionExpiredController.onPageLoad.url)
    }

    "populate the view correctly on a GET when the question has previously been answered and address line 2 and county are None" in {
      val validData       = Map(PropertyAddressId.toString -> Json.toJson(PropertyAddress("value 1", None, "value 3", None, "value 5")))
      val getRelevantData = FakeDataRetrievalAction(Some(CacheMap(cacheMapId, validData)))

      val result = controller(getRelevantData).onPageLoad(NormalMode)(getRequest)

      contentAsString(result) shouldBe viewAsString(propertyAddressForm.fill(PropertyAddress("value 1", None, "value 3", None, "value 5")))
    }

    "redirect to the next page when valid data is submitted and address line 2 and county are None" in {
      val postRequest = getRequest.withMethod("POST").withFormUrlEncodedBody(("addressLine1", "value 1"), ("town", "value 3"), ("postcode", "BB11BB"))

      val result = controller().onSubmit(NormalMode)(postRequest)

      status(result)           shouldBe SEE_OTHER
      redirectLocation(result) shouldBe Some(onwardRoute.url)
    }

    "show the existing-address help text for an existing enquiry" in {
      val answers = UserAnswers(CacheMap(cacheMapId, Map(ContactReasonId.toString -> play.api.libs.json.JsString("more_details"))))

      controller().helpTextKey(answers) shouldBe Some("propertyAddress.existing_address")
    }

    "omit the existing-address help text for a new enquiry" in {
      controller().helpTextKey(UserAnswers(emptyCacheMap)) shouldBe None
    }
  }
