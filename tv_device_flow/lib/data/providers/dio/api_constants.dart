import 'package:flutter_dotenv/flutter_dotenv.dart';

class ApiConstants {
  ApiConstants._();

  static String get baseUrl => dotenv.get('BASE_URL', fallback: "http://192.168.15.4:8081");

  static const int receiveTimeout = 20;
  static const int connectionTimeout = 20;
  static const int apiTimeOut = 20;
  static const String headerInterceptorKey = "requiresToken";
  static const String applicationJson = "application/json";


  // ENDPOINTS
  static const String users = '/users';
  static const String accountApiBaseUrl = "/v1/account";
  static const String success = "success";
}
