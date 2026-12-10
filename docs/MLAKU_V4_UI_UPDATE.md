# Mlaku V4 UI route and branding patch
Apply on top of V4. Back up/commit current source first. Only MainActivity.java, the logo asset and this document are included. The logo is derived from the supplied UI concept. No Gradle or manifest edits.
- Shared dark-green branded header, white script logo, lime wave on main content pages.
- Dedicated itinerary route screen from Result or Explore. Only active stops, ordered list with matching A/number/L/D markers, thin OSRM line, full route and selected segment, manual focus cycling. No extra finish point unless present in itinerary.
- Explore remains separate. Route distance/time depend on OSRM response; walking/public transit routes not provided by this patch. Focus is manual, not GPS-based turn-by-turn navigation.
- Java syntax parsing verified; Android compile and emulator not tested here. GPS acquisition, group budget and fallback algorithm unchanged. No claim of pixel-identical rendering.
