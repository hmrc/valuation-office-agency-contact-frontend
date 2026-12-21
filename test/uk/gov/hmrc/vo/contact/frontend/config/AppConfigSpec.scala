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

package uk.gov.hmrc.vo.contact.frontend.config

import play.api.test.FakeRequest
import uk.gov.hmrc.vo.contact.frontend.controllers.routes
import uk.gov.hmrc.vo.service.config.VOServiceConfig
import uk.gov.hmrc.vo.unit.test.BaseAppSpec

class AppConfigSpec extends BaseAppSpec:

  private val appConfig = inject[VOServiceConfig]

  "AppConfig" should {
    "be bound as the service configuration" in {
      appConfig shouldBe a[AppConfig]
    }

    "provide the service routes and sign-out call" in {
      appConfig.serviceLocalRoot shouldBe routes.Application.start()
      appConfig.serviceMenuHome  shouldBe routes.Application.start()
      appConfig.theFirstPage     shouldBe routes.ContactReasonController.redirect
      appConfig.signOutCall      shouldBe Some(routes.Application.logout())
    }

    "use the sign-out call when a timeout occurs" in {
      appConfig.timeoutCall(using FakeRequest()) shouldBe appConfig.signOutCall
    }

    "enable Welsh translation" in {
      appConfig.isWelshTranslationAvailable shouldBe true
    }

    "provide the stylesheet" in {
      appConfig.stylesheet shouldBe Some(_root_.controllers.routes.Assets.versioned("stylesheets/app.min.css"))
    }

    "enable the notification banner on the service home and contact reason pages" in {
      appConfig.notificationBannerEnabledOn shouldBe Set(
        routes.Application.start(),
        routes.ContactReasonController.onPageLoad
      )
    }

    "exclude contact, unavailable, and expired-session pages from the timeout dialog" in {
      appConfig.timeoutDialogEnabledExcept shouldBe Set(
        routes.ContactReasonController.onPageLoad,
        routes.ServiceUnavailableController.show(),
        routes.SessionExpiredController.onPageLoad
      )
    }
  }
