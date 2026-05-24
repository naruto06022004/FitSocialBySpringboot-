class FitnetConfig {
  static String get apiBaseUrl {
    const override = String.fromEnvironment('API_BASE_URL');
    if (override.isNotEmpty) return override;

    return 'http://localhost:8282';
  }

  static String get authBaseUrl {
    const override = String.fromEnvironment('AUTH_BASE_URL');
    if (override.isNotEmpty) return override;
    return apiBaseUrl;
  }
}
