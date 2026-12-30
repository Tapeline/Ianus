'use strict';

const express = require('express');
const session = require('express-session');
const {
  discovery,
  buildAuthorizationUrl,
  authorizationCodeGrant,
  fetchUserInfo,
  randomState,
  randomNonce,
  randomPKCECodeVerifier,
  calculatePKCECodeChallenge,
  allowInsecureRequests,
} = require('openid-client');

const ISSUER_URL = process.env.ISSUER_URL || 'http://localhost:8080';
const PORT = process.env.PORT || 9009;
const CLIENT_ID = process.env.CLIENT_ID || 'dockerclient';
const CLIENT_SECRET = process.env.CLIENT_SECRET || 'secret';

const REDIRECT_URI = `http://localhost:${PORT}/callback`;

const app = express();
app.use(
  session({
    secret: 'ianus-oidc-test-secret',
    resave: false,
    saveUninitialized: false,
    cookie: { maxAge: 10 * 60 * 1000 },
  })
);

let configPromise = null;

function getConfig() {
  if (!configPromise) {
    configPromise = discovery(
      new URL(ISSUER_URL),
      CLIENT_ID,
      {
        client_secret: CLIENT_SECRET,
        redirect_uris: [REDIRECT_URI],
        response_types: ['code'],
        token_endpoint_auth_method: 'client_secret_basic',
      },
      undefined,
      { execute: [allowInsecureRequests] } // dev-only: Ianus runs on plain HTTP
    );
  }
  return configPromise;
}

app.get('/', (req, res) => {
  res.type('html').send(`
    <h2>OIDC test client</h2>
    <p>This app logs in through Ianus using the OpenID Connect authorization code flow (PKCE + state + nonce, RS256 id_token validation via JWKS, UserInfo call).</p>
    <p><a href="/login">Log in with Ianus</a></p>
  `);
});

app.get('/login', async (req, res) => {
  try {
    const config = await getConfig();
    const state = randomState();
    const nonce = randomNonce();
    const codeVerifier = randomPKCECodeVerifier();
    const codeChallenge = await calculatePKCECodeChallenge(codeVerifier);
    req.session.state = state;
    req.session.nonce = nonce;
    req.session.codeVerifier = codeVerifier;
    const authUrl = buildAuthorizationUrl(config, {
      redirect_uri: REDIRECT_URI,
      scope: 'openid',
      state,
      nonce,
      code_challenge: codeChallenge,
      code_challenge_method: 'S256',
    });
    res.redirect(authUrl.href);
  } catch (err) {
    res.status(500).type('html').send(errorPage('Failed to start login', err));
  }
});

app.get('/callback', async (req, res) => {
  try {
    const config = await getConfig();
    const tokens = await authorizationCodeGrant(
      config,
      new URL(req.url, `http://localhost:${PORT}`),
      {
        expectedState: req.session.state,
        expectedNonce: req.session.nonce,
        pkceCodeVerifier: req.session.codeVerifier,
      }
    );
    const claims = tokens.claims();
    const userinfo = await fetchUserInfo(config, tokens.access_token, claims.sub);
    res.type('html').send(resultPage(claims, userinfo, tokens));
  } catch (err) {
    res.status(500).type('html').send(errorPage('OIDC callback failed', err));
  }
});

function resultPage(claims, userinfo, tokens) {
  const rows = (obj) =>
    Object.entries(obj)
      .map(([k, v]) => `<tr><td>${escapeHtml(k)}</td><td>${escapeHtml(JSON.stringify(v))}</td></tr>`)
      .join('\n');
  return `
    <h2>Login successful</h2>
    <h3>id_token claims (validated: signature, iss, aud, exp, nonce)</h3>
    <table border="1" cellpadding="4">${rows(claims)}</table>
    <h3>UserInfo endpoint response (sub check passed)</h3>
    <table border="1" cellpadding="4">${rows(userinfo)}</table>
    <h3>Tokens</h3>
    <table border="1" cellpadding="4">${rows({
      access_token: tokens.access_token,
      token_type: tokens.token_type,
      expires_in: tokens.expires_in,
      scope: tokens.scope,
      refresh_token: tokens.refresh_token,
    })}</table>
    <p><a href="/">Back</a></p>
  `;
}

function errorPage(title, err) {
  const chain = [];
  let cur = err;
  while (cur) {
    chain.push(cur.message || String(cur));
    cur = cur.cause;
  }
  return `
    <h2>${escapeHtml(title)}</h2>
    <pre>${escapeHtml(chain.join('\n--- caused by ---\n'))}</pre>
    <p><a href="/">Back</a></p>
  `;
}

function escapeHtml(s) {
  return String(s)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

app.listen(PORT, () => {
  console.log(`OIDC test client listening on http://localhost:${PORT}, issuer ${ISSUER_URL}`);
});