/*
 * Load this before any other app script on every page.
 *
 * 1. CSRF: Spring Security puts the CSRF token in the XSRF-TOKEN cookie. This copies it into the
 *    X-XSRF-TOKEN header of every same-origin fetch() and XMLHttpRequest (which jQuery uses) that
 *    changes data (POST, PUT, PATCH, DELETE), so existing calls need no changes.
 * 2. escapeHtml(): use it for every server value placed into innerHTML or a template string.
 */
(function () {
    'use strict';

    var SAFE_METHODS = ['GET', 'HEAD', 'OPTIONS', 'TRACE'];

    function readCsrfToken() {
        var match = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]*)/);
        return match ? decodeURIComponent(match[1]) : null;
    }

    function needsToken(method, url) {
        if (SAFE_METHODS.indexOf(String(method || 'GET').toUpperCase()) !== -1) {
            return false;
        }
        try {
            return new URL(url, window.location.href).origin === window.location.origin;
        } catch (e) {
            return false;
        }
    }

    // fetch()
    if (window.fetch) {
        var originalFetch = window.fetch;
        window.fetch = function (input, init) {
            init = init || {};
            var url = (input && typeof input === 'object' && 'url' in input) ? input.url : input;
            var method = init.method || (input && typeof input === 'object' && input.method) || 'GET';
            var token = readCsrfToken();
            if (token && needsToken(method, url)) {
                var headers = new Headers(init.headers || (input && typeof input === 'object' ? input.headers : undefined));
                headers.set('X-XSRF-TOKEN', token);
                init = Object.assign({}, init, { headers: headers });
            }
            return originalFetch.call(this, input, init);
        };
    }

    // XMLHttpRequest (covers $.ajax, $.post, ...)
    var originalOpen = XMLHttpRequest.prototype.open;
    var originalSend = XMLHttpRequest.prototype.send;
    XMLHttpRequest.prototype.open = function (method, url) {
        this._csrfMethod = method;
        this._csrfUrl = url;
        return originalOpen.apply(this, arguments);
    };
    XMLHttpRequest.prototype.send = function () {
        var token = readCsrfToken();
        if (token && needsToken(this._csrfMethod, this._csrfUrl)) {
            this.setRequestHeader('X-XSRF-TOKEN', token);
        }
        return originalSend.apply(this, arguments);
    };

    // HTML escaping for values inserted with innerHTML / template literals
    var HTML_ESCAPES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;', '`': '&#96;' };
    window.escapeHtml = function (value) {
        if (value === null || value === undefined) {
            return '';
        }
        return String(value).replace(/[&<>"'`]/g, function (ch) {
            return HTML_ESCAPES[ch];
        });
    };
})();
