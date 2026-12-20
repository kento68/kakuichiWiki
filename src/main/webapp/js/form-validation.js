"use strict";
// ------------------------------------------------------------
// 処理概要：form入力値を送信前に正規化・検証する
// 目的　　：表記ゆれと入力ミスを防ぎ、登録前に分かりやすく案内する
// 注意点　：サーバー側でも同じ検証を行う。パスワードは変換しない
// ------------------------------------------------------------
(function () {
    // EclipseのJavaScript検査にも対応するES5構文で、Unicodeの空白を半角に統一する。
    function normalize(value) {
        return value.replace(/[！-～]/g, function (ch) {
            return String.fromCharCode(ch.charCodeAt(0) - 0xfee0);
        }).replace(/[\u0020\u00a0\u1680\u2000-\u200a\u202f\u205f\u3000]/g, " ")
            .trim().replace(/ +/g, " ");
    }
    // 全角カタカナと濁点の組合せを逆引きし、半角表記へ揃える。
    // MapやString.normalizeに依存せず、対応する全角・半角文字を同じ位置に並べる。
    var halfKana = "｡｢｣､･ｦｧｨｩｪｫｬｭｮｯｰｱｲｳｴｵｶｷｸｹｺｻｼｽｾｿﾀﾁﾂﾃﾄﾅﾆﾇﾈﾉﾊﾋﾌﾍﾎﾏﾐﾑﾒﾓﾔﾕﾖﾗﾘﾙﾚﾛﾜﾝﾞﾟ";
    var fullKana = "。「」、・ヲァィゥェォャュョッーアイウエオカキクケコサシスセソタチツテトナニヌネノハヒフヘホマミムメモヤユヨラリルレロワン\u3099\u309a";
    var voicedKana = "ヴガギグゲゴザジズゼゾダヂヅデドバビブベボパピプペポヷヺ";
    var voicedHalf = ["ｳﾞ", "ｶﾞ", "ｷﾞ", "ｸﾞ", "ｹﾞ", "ｺﾞ", "ｻﾞ", "ｼﾞ", "ｽﾞ", "ｾﾞ", "ｿﾞ",
        "ﾀﾞ", "ﾁﾞ", "ﾂﾞ", "ﾃﾞ", "ﾄﾞ", "ﾊﾞ", "ﾋﾞ", "ﾌﾞ", "ﾍﾞ", "ﾎﾞ",
        "ﾊﾟ", "ﾋﾟ", "ﾌﾟ", "ﾍﾟ", "ﾎﾟ", "ﾜﾞ", "ｦﾞ"];
    function reading(value) {
        var result = "";
        var i;
        for (i = 0; i < value.length; i++) {
            var cp = value.charCodeAt(i);
            var full = cp >= 0x3041 && cp <= 0x3096 ? String.fromCharCode(cp + 0x60) : value.charAt(i);
            var voicedIndex = voicedKana.indexOf(full);
            var index = fullKana.indexOf(full);
            result += voicedIndex >= 0 ? voicedHalf[voicedIndex] : index >= 0 ? halfKana.charAt(index) : full;
        }
        return result;
    }
    function prepare(input) {
        var value=normalize(input.value);
        if(input.hasAttribute("data-multiline"))value=value.replace(/\r\n?/g,"\n").split("\n").map(normalize).join("\n");
        if(input.hasAttribute("data-reading"))value=reading(value);
        input.value=value;input.setCustomValidity("");
        // 制御文字・書式制御文字・Unicode改行・サロゲート（絵文字等も含む）を拒否する。
        var forbidden=/[<>"'`\\;&|\u0000-\u0008\u000b-\u001f\u007f-\u009f\u00ad\u0600-\u0605\u061c\u06dd\u070f\u0890-\u0891\u08e2\u180e\u200b-\u200f\u2028-\u202e\u2060-\u2064\u2066-\u206f\ud800-\udfff\ufeff\ufff9-\ufffb]/;
        if(forbidden.test(value)||(!input.hasAttribute("data-multiline")&&/[\n\r\t]/.test(value))||/\t/.test(value))
            input.setCustomValidity("使用できない記号や制御文字が含まれています。");
    }
    // TextEncoderがない環境でも、パスワードを変換せずUTF-8のバイト数を検証する。
    function utf8Length(value) {
        var length = 0;
        var i;
        for (i = 0; i < value.length; i++) {
            var cp = value.charCodeAt(i);
            if (cp < 0x80) {
                length++;
            } else if (cp < 0x800) {
                length += 2;
            } else if (cp >= 0xd800 && cp <= 0xdbff && i + 1 < value.length
                    && value.charCodeAt(i + 1) >= 0xdc00 && value.charCodeAt(i + 1) <= 0xdfff) {
                length += 4;
                i++;
            } else {
                length += 3;
            }
        }
        return length;
    }
    // NodeList.forEachの有無に依存しない共通ループ。
    function each(elements, action) {
        var i;
        for (i = 0; i < elements.length; i++) {
            action(elements[i]);
        }
    }
    each(document.querySelectorAll("[data-normalize]"), function (input) {
        input.addEventListener("blur", function () { prepare(input); });
        input.addEventListener("input", function () { input.setCustomValidity(""); });
    });
    each(document.querySelectorAll("form"), function (form) {
        // ブラウザの標準検証より先に全角数字等を変換するため、送信イベントで検証する。
        form.noValidate=true;
        form.addEventListener("submit", function (event) {
            each(form.querySelectorAll("[data-normalize]"), prepare);
            each(form.querySelectorAll('input[type="password"]'), function (input) {
                input.setCustomValidity(utf8Length(input.value)>72?"パスワードはUTF-8で72バイト以内です。":"");
            });
            if(!form.reportValidity()){event.preventDefault();return;}
            var message = form.getAttribute("data-confirm");
            if(message&&!window.confirm(message)){event.preventDefault();}
        });
    });
    // 関連用語の選択結果を送信用ID欄へ追加し、重複指定を防ぐ。
    var addRelated = document.getElementById("addRelated");
    if (addRelated) {
        addRelated.addEventListener("click", function () {
            var choice = document.getElementById("relatedChoice");
            var input = document.getElementById("relations");
            if (!choice || !input || !choice.value) {
                return;
            }
            var ids = input.value.split(",").map(normalize).filter(Boolean);
            var unique = [];
            ids.push(choice.value);
            each(ids, function (id) {
                if (unique.indexOf(id) < 0) {
                    unique.push(id);
                }
            });
            input.value = unique.join(",");
        });
    }
}());
