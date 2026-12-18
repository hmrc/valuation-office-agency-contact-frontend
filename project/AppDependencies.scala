import sbt.*

object AppDependencies {

  private val bootstrapVersion = "10.10.0"
  private val playFrontendHmrc = "13.19.0"
  private val voServiceVersion = "0.20.0"
  private val hmrcMongoVersion = "2.15.0"

  // Test dependencies
  private val voTestVersion = "0.10.0"

  private val compile = Seq(
    // Temporary for VOA-3704 ContactForms: Resolve newly identified vulnerability findings
    // to fix bootstrap-frontend-play-30
    "com.rabbitmq" % "amqp-client"      % "5.38.0",
    "io.netty"     % "netty-codec-base" % "4.2.22.Final",
    "io.netty"     % "netty-handler"    % "4.2.22.Final",

    "uk.gov.hmrc"       %% "bootstrap-frontend-play-30" % bootstrapVersion,
    "uk.gov.hmrc"       %% "play-frontend-hmrc-play-30" % playFrontendHmrc,
    "uk.gov.hmrc"       %% "vo-frontend-service"        % voServiceVersion,
    "uk.gov.hmrc.mongo" %% "hmrc-mongo-play-30"         % hmrcMongoVersion
  )

  private val test = Seq(
    "uk.gov.hmrc" %% "bootstrap-test-play-30" % bootstrapVersion % Test,
    "uk.gov.hmrc" %% "vo-unit-test"           % voTestVersion    % Test
  )

  val appDependencies: Seq[ModuleID] = compile ++ test

}
