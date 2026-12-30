@template.base.entry-card-page(
title = "Account consent",
cardTitle = @`<h2 class="mdl-card__title-text">Ianus</h2>`,
cardContent = @`
    <p>App <span id="app-name"></span> wants you to authorise access to following scopes of your account:</p>
    <ul id="scopes"></ul>
    <p id="error-container"></p>
`,
cardActions = @`
    <button
            class="mdl-button mdl-button--primary mdl-js-button mdl-js-ripple-effect"
            id="reject-btn">Reject</button>
    <button
            class="mdl-button mdl-button--primary mdl-js-button mdl-js-ripple-effect"
            id="accept-btn">Accept</button>`,
extendScripts = @`
    <script>
        $(document).ready(() => {
            var params = new URLSearchParams(window.location.search);
            $("#app-name").text(params.get("appName"));
            $("#scopes").html("");
            for (var scope of params.get("scopes").split(" ")) {
                $("#scopes").append("<li>"+scope+"</li>");
            }
        })
        $("#accept-btn").click((e) => {
            var params = new URLSearchParams(window.location.search);
            e.preventDefault()
            makeBtnLoading($("#accept-btn"))
            fetch("/api/v1/connect/authorize", {
                method: "POST",
                credentials: 'include',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({intent: params.get("intent")}),
                redirect: 'manual'
            }).then((resp) => {
                if (resp.type === 'opaqueredirect') {
                    window.location.href = resp.url;
                    return;
                }
                resp.json().then(data => {
                    var errorContainer = $("#error-container");
                    errorContainer.text(data.message || 'Failed');
                    errorContainer.show();
                })
            }).catch(
                displayExcAt("#error-container")
            ).finally(() => unmakeBtnLoading($("#accept-btn")))
        })
    </script>
`
)

