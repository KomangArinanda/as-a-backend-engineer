// Filter untuk API mitra.
protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
        throws ServletException, IOException {
    String h = req.getHeader("Authorization");
    if (h != null && h.startsWith("Bearer ")) {
        String payload = new String(Base64.getUrlDecoder().decode(h.substring(7).split("\\.")[1]));
        var klaim = json.readTree(payload);
        var auth = new UsernamePasswordAuthenticationToken(klaim.get("sub").asString(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + klaim.get("role").asString())));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
    chain.doFilter(req, res);
}
