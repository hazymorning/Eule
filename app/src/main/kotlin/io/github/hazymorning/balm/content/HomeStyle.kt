package io.github.hazymorning.balm.content

/**
 * The stylesheet and the script of the Home style: flat tiles and cards in quiet tones, sheets that open from the
 * bottom and a menu bar, for day and night.
 */
object HomeStyle {
    /** Material Symbols, outlined, and filled where a device that is on shows the filled one; the app shows them too. */
    val ICONS = mapOf(
        "lightbulb" to "M480-80q-33 0-56.5-23.5T400-160h160q0 33-23.5 56.5T480-80ZM320-200v-80h320v80H320Zm10-120q-69-41" +
            "-109.5-110T180-580q0-125 87.5-212.5T480-880q125 0 212.5 87.5T780-580q0 81-40.5 150T630-320H330Zm" +
            "24-80h252q45-32 69.5-79T700-580q0-92-64-156t-156-64q-92 0-156 64t-64 156q0 54 24.5 101t69.5 79Zm" +
            "126 0Z",
        "lightbulb-on" to "M480-80q-33 0-56.5-23.5T400-160h160q0 33-23.5 56.5T480-80ZM320-200v-80h320v80H320Zm10-120q-69-41" +
            "-109.5-110T180-580q0-125 87.5-212.5T480-880q125 0 212.5 87.5T780-580q0 81-40.5 150T630-320H330Z",
        "toggle" to "M280-240q-100 0-170-70T40-480q0-100 70-170t170-70h400q100 0 170 70t70 170q0 100-70 170t-170 70H280Zm0-80h4" +
            "00q66 0 113-47t47-113q0-66-47-113t-113-47H280q-66 0-113 47t-47 113q0 66 47 113t113 47Zm400-40q50 0 8" +
            "5-35t35-85q0-50-35-85t-85-35q-50 0-85 35t-35 85q0 50 35 85t85 35ZM480-480Z",
        "toggle-on" to "M280-240q-100 0-170-70T40-480q0-100 70-170t170-70h400q100 0 170 70t70 170q0 100-70 170t-170 70H280Zm40" +
            "0-120q50 0 85-35t35-85q0-50-35-85t-85-35q-50 0-85 35t-35 85q0 50 35 85t85 35Z",
        "power" to "M360-240h240v-108l-120-120-120 120v108Zm-80 80v-220l120-120v-140h-80v-160h80v120h80v-120h80v120h80v120h80v" +
            "160h-80v140l120 120v220H280Zm80-80h240-240Z",
        "power-on" to "M280-160v-220l120-120v-140h-80v-160h80v120h80v-120h80v120h80v120h80v160h-80v140l120 120v220H280Z",
        "fan" to "M424-80q-51 0-77.5-30.5T320-180q0-26 11.5-50.5T367-271q22-14 35.5-36t18.5-47l-12-6q-6-3-11-7l-92 33q-17 6-33" +
            " 10t-33 4q-63 0-111-55.5T80-536q0-51 30.5-77.5T179-640q26 0 51 11.5t41 35.5q14 22 36 35.5t47 18.5l6-12" +
            "q3-6 7-11l-33-92q-6-17-10-33t-4-32q0-64 55.5-112T536-880q51 0 77.5 30.5T640-781q0 26-11.5 51T593-689q-" +
            "22 14-35.5 36T539-606l12 6q6 3 11 7l92-34q17-6 32.5-9.5T719-640q81 0 121 67t40 149q0 51-32 77.5T777-32" +
            "0q-25 0-48.5-11.5T689-367q-14-22-36-35.5T606-421l-6 12q-3 6-7 11l33 92q6 16 10 30.5t4 30.5q1 65-54 115" +
            "T424-80Zm56-340q25 0 42.5-17.5T540-480q0-25-17.5-42.5T480-540q-25 0-42.5 17.5T420-480q0 25 17.5 42.5T4" +
            "80-420Zm-46-192q6-2 12-3.5t12-2.5q10-42 32-79t58-61q9-6 14.5-15t5.5-20q0-15-9-21.5t-23-6.5q-47 0-81 33" +
            ".5T420-704q0 18 3.5 33.5T434-612ZM240-400q14 0 33-7l99-35q-2-6-3.5-12t-2.5-12q-42-10-79-32.5T226-557q" +
            "-6-8-14-14.5t-19-8.5q-24 0-28.5 18t-4.5 27q0 64 25 99.5t55 35.5Zm184 240q47 0 81.5-33.5T540-260q0-17-1" +
            "1-46l-35-99q-6 2-12 3.5t-12 2.5q-10 42-32 79t-58 61q-9 6-14.5 15t-5.5 20q0 13 9 21.5t21 3.5Zm353-240q2" +
            "4 0 33.5-20.5T800-424q0-64-31-100t-50-36q-11 0-21 2.5t-21 6.5l-89 32q2 6 4 12t3 12q42 10 78.5 32t60.5 " +
            "58q6 9 15 14.5t20 5.5Z",
        "fan-on" to "M424-80q-51 0-77.5-30.5T320-180q0-26 11.5-50.5T367-271q22-14 35.5-36t18.5-47l-12-6q-6-3-11-7l-92 33q-17" +
            " 6-33 10t-33 4q-63 0-111-55.5T80-536q0-51 30.5-77.5T179-640q26 0 51 11.5t41 35.5q14 22 36 35.5t47 18.5" +
            "l6-12q3-6 7-11l-33-92q-6-17-10-33t-4-32q0-64 55.5-112T536-880q51 0 77.5 30.5T640-781q0 26-11.5 51T593-" +
            "689q-22 14-35.5 36T539-606l12 6q6 3 11 7l92-34q17-6 32.5-9.5T719-640q81 0 121 67t40 149q0 51-32 77.5T7" +
            "77-320q-25 0-48.5-11.5T689-367q-14-22-36-35.5T606-421l-6 12q-3 6-7 11l33 92q6 16 10 30.5t4 30.5q1 65-5" +
            "4 115T424-80Zm56-340q25 0 42.5-17.5T540-480q0-25-17.5-42.5T480-540q-25 0-42.5 17.5T420-480q0 25 17.5 4" +
            "2.5T480-420Z",
        "thermostat" to "M480-80q-83 0-141.5-58.5T280-280q0-48 21-89.5t59-70.5v-320q0-50 35-85t85-35q50 0 85 35t35 85v320q38 2" +
            "9 59 70.5t21 89.5q0 83-58.5 141.5T480-80Zm-40-440h80v-40h-40v-40h40v-80h-40v-40h40v-40q0-17-11.5-28." +
            "5T480-800q-17 0-28.5 11.5T440-760v240Z",
        "temperature" to "M480-80q-83 0-141.5-58.5T280-280q0-48 21-89.5t59-70.5v-320q0-50 35-85t85-35q50 0 85 35t35 85v320q38 2" +
            "9 59 70.5t21 89.5q0 83-58.5 141.5T480-80Zm0-80q50 0 85-35t35-85q0-29-12.5-54T552-376l-32-24v-360q0-1" +
            "7-11.5-28.5T480-800q-17 0-28.5 11.5T440-760v360l-32 24q-23 17-35.5 42T360-280q0 50 35 85t85 35Zm0-120Z",
        "humidity" to "M580-240q25 0 42.5-17.5T640-300q0-25-17.5-42.5T580-360q-25 0-42.5 17.5T520-300q0 25 17.5 42.5T580-240Zm" +
            "-202-2 260-260-56-56-260 260 56 56Zm2-198q25 0 42.5-17.5T440-500q0-25-17.5-42.5T380-560q-25 0-42.5 1" +
            "7.5T320-500q0 25 17.5 42.5T380-440ZM480-80q-137 0-228.5-94T160-408q0-100 79.5-217.5T480-880q161 137 " +
            "240.5 254.5T800-408q0 140-91.5 234T480-80Zm0-80q104 0 172-70.5T720-408q0-73-60.5-165T480-774Q361-665" +
            " 300.5-573T240-408q0 107 68 177.5T480-160Zm0-320Z",
        "sensor" to "M197-197q-54-55-85.5-127.5T80-480q0-84 31.5-156.5T197-763l57 57q-44 44-69 102t-25 124q0 67 25 125t69 101l" +
            "-57 57Zm113-113q-32-33-51-76.5T240-480q0-51 19-94.5t51-75.5l57 57q-22 22-34.5 51T320-480q0 33 12.5 62" +
            "t34.5 51l-57 57Zm170-90q-33 0-56.5-23.5T400-480q0-33 23.5-56.5T480-560q33 0 56.5 23.5T560-480q0 33-2" +
            "3.5 56.5T480-400Zm170 90-57-57q22-22 34.5-51t12.5-62q0-33-12.5-62T593-593l57-57q32 32 51 75.5t19 94." +
            "5q0 50-19 93.5T650-310Zm113 113-57-57q44-44 69-102t25-124q0-67-25-125t-69-101l57-57q54 54 85.5 126.5" +
            "T880-480q0 83-31.5 155.5T763-197Z",
        "palette" to "M480-80q-82 0-155-31.5t-127.5-86Q143-252 111.5-325T80-480q0-83 32.5-156t88-127Q256-817 330-848.5T488-880" +
            "q80 0 151 27.5t124.5 76q53.5 48.5 85 115T880-518q0 115-70 176.5T640-280h-74q-9 0-12.5 5t-3.5 11q0 12 " +
            "15 34.5t15 51.5q0 50-27.5 74T480-80Zm0-400Zm-220 40q26 0 43-17t17-43q0-26-17-43t-43-17q-26 0-43 17t-1" +
            "7 43q0 26 17 43t43 17Zm120-160q26 0 43-17t17-43q0-26-17-43t-43-17q-26 0-43 17t-17 43q0 26 17 43t43 17" +
            "Zm200 0q26 0 43-17t17-43q0-26-17-43t-43-17q-26 0-43 17t-17 43q0 26 17 43t43 17Zm120 160q26 0 43-17t17" +
            "-43q0-26-17-43t-43-17q-26 0-43 17t-17 43q0 26 17 43t43 17ZM480-160q9 0 14.5-5t5.5-13q0-14-15-33t-15-5" +
            "7q0-42 29-67t71-25h70q66 0 113-38.5T800-518q0-121-92.5-201.5T488-800q-136 0-232 93t-96 227q0 133 93.5" +
            " 226.5T480-160Z",
        "play" to "M320-200v-560l440 280-440 280Zm80-280Zm0 134 210-134-210-134v268Z",
        "pause" to "M520-200v-560h240v560H520Zm-320 0v-560h240v560H200Zm400-80h80v-400h-80v400Zm-320 0h80v-400h-80v400Zm0-400" +
            "v400-400Zm320 0v400-400Z",
        "previous" to "M220-240v-480h80v480h-80Zm520 0L380-480l360-240v480Zm-80-240Zm0 90v-180l-136 90 136 90Z",
        "next" to "M660-240v-480h80v480h-80Zm-440 0v-480l360 240-360 240Zm80-240Zm0 90 136-90-136-90v180Z",
        "volume" to "M560-131v-82q90-26 145-100t55-168q0-94-55-168T560-749v-82q124 28 202 125.5T840-481q0 127-78 224.5T560-131" +
            "ZM120-360v-240h160l200-200v640L280-360H120Zm440 40v-322q47 22 73.5 66t26.5 96q0 51-26.5 94.5T560-320Z" +
            "M400-606l-86 86H200v80h114l86 86v-252ZM300-480Z",
        "music" to "M400-120q-66 0-113-47t-47-113q0-66 47-113t113-47q23 0 42.5 5.5T480-418v-422h240v160H560v400q0 66-47 113t-1" +
            "13 47Z",
        "camera" to "M160-160q-33 0-56.5-23.5T80-240v-480q0-33 23.5-56.5T160-800h480q33 0 56.5 23.5T720-720v180l160-160v440L72" +
            "0-420v180q0 33-23.5 56.5T640-160H160Zm0-80h480v-480H160v480Zm0 0v-480 480Z",
        "home" to "M240-200h120v-240h240v240h120v-360L480-740 240-560v360Zm-80 80v-480l320-240 320 240v480H520v-240h-80v240H16" +
            "0Zm320-350Z",
        "home-on" to "M160-120v-480l320-240 320 240v480H560v-280H400v280H160Z",
        "close" to "m256-200-56-56 224-224-224-224 56-56 224 224 224-224 56 56-224 224 224 224-56 56-224-224-224 224Z",
        "add" to "M440-440H200v-80h240v-240h80v240h240v80H520v240h-80v-240Z",
        "remove" to "M200-440v-80h560v80H200Z",
        "script" to "m380-300 280-180-280-180v360ZM480-80q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763" +
            "q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127" +
            " 85.5T480-80Zm0-80q134 0 227-93t93-227q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93" +
            "Zm0-320Z",
    )

    /** Each icon as a variable, so that a rule can swap one for another, and as a class that draws it. */
    private val ICON_CSS = ":root {\n" + ICONS.entries.joinToString("\n") { (name, path) ->
        "  --icon-$name: url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 -960 960 960'%3E" +
            "%3Cpath d='$path'/%3E%3C/svg%3E\");"
    } + "\n}\n\n" + ICONS.keys.filterNot { it.endsWith("-on") }.joinToString("\n") { ".icon-$it { --icon: var(--icon-$it); }" }

    val STYLESHEET = """
        /*
         * Home style: flat tiles, cards and sheets in quiet tones, for day and night. Surfaces stand out by their tone,
         * and in daylight by a faint shadow; nothing has a border. Copy any block below into a module of your own:
         * the classes are the same everywhere.
         */
        :root {
          --page: #ffffff;
          --tile: #eef1f6;
          --control: #dde3ea;
          --ink: #1f1f1f;
          --ink-muted: #444746;
          --ink-faint: #747775;
          --blue: #d3e3fd;
          --on-blue: #041e49;
          --yellow: #fef3cd;
          --yellow-fill: #fde293;
          --peach: #ffdbcb;
          --accent: #0b57d0;
          --sheet: #ffffff;
          --dock: #f0f4f9;
          --scrim: rgb(0 0 0 / 0.32);
          --shadow: 0 1px 2px rgb(31 31 31 / 0.06), 0 1px 4px rgb(31 31 31 / 0.04);
          --dock-shadow: 0 -1px 6px rgb(31 31 31 / 0.05);
          --radius: 22px;
          --gap: 12px;
          --edge: 16px;
          font: 16px/1.45 system-ui, sans-serif;
          color: var(--ink);
          background: var(--page);
          scroll-behavior: smooth;
        }

        @media (prefers-color-scheme: dark) {
          :root {
            --page: #131314;
            --tile: #2d2f33;
            --control: #3d4045;
            --ink: #e3e3e3;
            --ink-muted: #c4c7c5;
            --ink-faint: #8e918f;
            --blue: #364159;
            --on-blue: #d3e3fd;
            --yellow: #2f2e26;
            --yellow-fill: #5b5527;
            --peach: #5b3a2e;
            --accent: #a8c7fa;
            --sheet: #1e1f20;
            --dock: #1e1f20;
            --scrim: rgb(0 0 0 / 0.5);
            --shadow: none;
            --dock-shadow: none;
          }
        }

        body {
          background: var(--page);
        }

        /* Two columns on a phone, more where there is room; headings, cards and modules of your own span the row. */
        .board {
          grid-template-columns: repeat(2, minmax(0, 1fr));
          gap: var(--gap);
          padding: 8px var(--edge) 120px;
        }

        .board > .module {
          grid-column: 1 / -1;
          min-width: 0;
        }

        /* Tiles in a row are as tall as the tallest of them. */
        .board > .module:has(> .tile) {
          grid-column: auto;
          align-self: stretch;
          display: grid;
        }

        .board > .module:has(> .dock) {
          display: contents;
        }

        .board > .module:empty {
          display: none;
        }

        @media (min-width: 600px) {
          :root {
            --edge: 24px;
          }

          .board {
            grid-template-columns: repeat(4, minmax(0, 1fr));
          }

          .board > .module:has(> .card) {
            grid-column: span 2;
          }
        }

        @media (min-width: 1000px) {
          .board {
            grid-template-columns: repeat(6, minmax(0, 1fr));
            max-width: 1320px;
            margin: 0 auto;
          }
        }

        /* A module that uses none of these blocks still becomes a card. */
        .board > .module:not(:has(> .tile, > .card, > .section-title, > .home-header, > .chips, > .dock)) {
          padding: 20px;
          border-radius: var(--radius);
          background: var(--tile);
          box-shadow: var(--shadow);
        }

        h1, h2, p, figure {
          margin: 0;
        }

        button {
          font: inherit;
          color: inherit;
          border: 0;
          background: none;
          padding: 0;
          cursor: pointer;
        }

        /* Icons: always square, drawn in the color of their text, never on a background of their own */

        .icon {
          display: inline-block;
          flex: none;
          width: 24px;
          height: 24px;
          background: currentColor;
          -webkit-mask: var(--icon) center / contain no-repeat;
          mask: var(--icon) center / contain no-repeat;
        }

        /* ICONS */

        [data-state="on"] > .icon-lightbulb {
          --icon: var(--icon-lightbulb-on);
        }

        [data-state="on"] > .icon-power {
          --icon: var(--icon-power-on);
        }

        [data-state="on"] > .icon-toggle {
          --icon: var(--icon-toggle-on);
        }

        [data-state="on"] > .icon-fan {
          --icon: var(--icon-fan-on);
        }

        /* Text */

        .name {
          display: block;
          font-size: 15px;
          font-weight: 500;
          line-height: 20px;
        }

        .status {
          display: block;
          font-size: 13px;
          line-height: 18px;
          color: var(--ink-muted);
        }

        .status[data-off]::after {
          content: attr(data-off);
        }

        [data-state="on"] > .status[data-on]::after,
        [data-state="on"] > .text > .status[data-on]::after {
          content: attr(data-on);
        }

        [data-state="unavailable"] > .text > .status[data-unavailable]::after {
          content: attr(data-unavailable);
        }

        /* Headings */

        .home-header {
          padding: 24px 0 8px;
          text-align: center;
        }

        .home-header h1 {
          font-size: 28px;
          font-weight: 400;
          line-height: 36px;
        }

        .home-header p {
          margin-top: 4px;
          font-size: 14px;
          color: var(--ink-muted);
        }

        .section-title {
          padding: 20px 4px 0;
          font-size: 16px;
          font-weight: 500;
          line-height: 24px;
          scroll-margin-top: calc(var(--balm-inset-top, 0px) + 16px);
        }

        /* Chips: a row of areas, each opening its sheet */

        .chips {
          display: flex;
          gap: 10px;
          margin: 0 calc(var(--edge) * -1);
          padding: 4px var(--edge) 8px;
          overflow-x: auto;
          overscroll-behavior-x: contain;
          scrollbar-width: none;
        }

        .chips::-webkit-scrollbar {
          display: none;
        }

        .chip {
          flex: none;
          display: flex;
          align-items: center;
          gap: 12px;
          min-width: 148px;
          min-height: 64px;
          padding: 10px 20px 10px 16px;
          border-radius: 20px;
          background: var(--tile);
          box-shadow: var(--shadow);
          text-align: left;
          transition: scale 150ms ease-out;
        }

        .chip.lighting {
          background: var(--yellow);
        }

        .chip.climate {
          background: var(--peach);
        }

        .chip.cameras {
          background: var(--blue);
        }

        .chip .text {
          display: grid;
        }

        .chip .name {
          font-size: 14px;
        }

        .chip .status {
          font-size: 12px;
          line-height: 16px;
        }

        /* Tiles: tap to switch, drag across a light to dim it, hold it for its sheet */

        .tile {
          position: relative;
          isolation: isolate;
          display: flex;
          align-items: center;
          gap: 16px;
          width: 100%;
          min-height: 84px;
          padding: 12px 16px;
          border-radius: var(--radius);
          background: var(--tile);
          color: var(--ink);
          box-shadow: var(--shadow);
          overflow: hidden;
          text-align: left;
          -webkit-user-select: none;
          user-select: none;
          -webkit-touch-callout: none;
          touch-action: pan-y;
          transition: background-color 200ms ease-out, scale 150ms ease-out;
        }

        .tile:has(> .toggle) {
          padding: 0;
        }

        .tile > .toggle {
          position: relative;
          z-index: 1;
          display: flex;
          align-items: center;
          gap: 16px;
          flex: 1;
          align-self: stretch;
          min-width: 0;
          padding: 12px 16px;
          text-align: left;
        }

        .tile .text {
          display: grid;
          gap: 2px;
          min-width: 0;
        }

        .tile .name {
          display: -webkit-box;
          -webkit-box-orient: vertical;
          -webkit-line-clamp: 2;
          overflow: hidden;
        }

        .tile .status {
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
        }

        .tile[data-state="on"] {
          background: var(--blue);
        }

        .tile[data-state="on"] .icon {
          color: var(--on-blue);
        }

        .tile.light[data-state="on"] {
          background: var(--yellow);
        }

        .tile.light[data-state="on"] .icon {
          color: var(--ink);
        }

        .tile.climate:not([data-state="off"], [data-state="unavailable"], [data-state="missing"]) {
          background: var(--peach);
        }

        .tile.climate[data-state="cool"] {
          background: var(--blue);
        }

        .tile.started {
          background: var(--blue);
        }

        :is(button.tile, .chip, .tile:has(> .toggle)):active:not(.dragging) {
          scale: 0.97;
        }

        .tile.held {
          scale: 0.95;
        }

        /* The brightness of a light, filled from the left; a drag shows the finger's level until Home Assistant has it */

        .fill {
          position: absolute;
          inset: 0 auto 0 0;
          z-index: 0;
          width: calc(var(--level, 0) / var(--max, 255) * 100%);
          background: var(--yellow-fill);
          transition: width 240ms ease-out, height 240ms ease-out;
        }

        :not([data-state="on"]) > .fill {
          width: 0;
        }

        .dragging > .fill {
          width: var(--live);
          transition: none;
        }

        /* The slider that a drag sets: out of sight, but there for a screen reader */

        .level {
          position: absolute;
          left: 0;
          bottom: 0;
          width: 1px;
          height: 1px;
          margin: 0;
          opacity: 0;
          pointer-events: none;
        }

        /* Cards */

        .card {
          position: relative;
          overflow: hidden;
          border-radius: var(--radius);
          background: var(--tile);
          box-shadow: var(--shadow);
        }

        /* Media card */

        .media {
          display: grid;
          grid-template-columns: minmax(0, 1fr);
          gap: 12px;
          padding: 16px 16px 8px;
        }

        .media .now {
          display: flex;
          align-items: center;
          gap: 16px;
        }

        .media .art {
          position: relative;
          display: grid;
          place-items: center;
          flex: none;
          width: 56px;
          height: 56px;
          border-radius: 14px;
          overflow: hidden;
          color: var(--ink-muted);
        }

        .media .art img {
          position: absolute;
          inset: 0;
          width: 100%;
          height: 100%;
          object-fit: cover;
        }

        .media .art img[src=""] {
          display: none;
        }

        .media .text {
          flex: 1;
          min-width: 0;
        }

        .media .text > * {
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
        }

        .media .idle,
        .media:is([data-state="playing"], [data-state="paused"]) .text > :not(.idle) {
          display: block;
        }

        .media .text > :not(.idle),
        .media:is([data-state="playing"], [data-state="paused"]) .idle {
          display: none;
        }

        .play {
          display: grid;
          place-items: center;
          flex: none;
          width: 56px;
          height: 56px;
          border-radius: 50%;
          background: var(--control);
          color: var(--ink);
          transition: background-color 200ms ease-out, scale 150ms ease-out;
        }

        .play .icon-pause,
        .play[data-state="playing"] .icon-play {
          display: none;
        }

        .play[data-state="playing"] .icon-pause {
          display: inline-block;
        }

        .play[data-state="playing"] {
          background: var(--blue);
          color: var(--on-blue);
        }

        .timeline {
          display: flex;
          align-items: center;
          gap: 8px;
        }

        .skip {
          display: grid;
          place-items: center;
          flex: none;
          width: 48px;
          height: 48px;
          border-radius: 50%;
          color: var(--ink-muted);
          transition: scale 150ms ease-out;
        }

        .play:active,
        .skip:active {
          scale: 0.92;
        }

        .track {
          position: relative;
          flex: 1;
          height: 4px;
          border-radius: 2px;
          background: var(--control);
          overflow: hidden;
        }

        .progress {
          position: absolute;
          inset: 0 auto 0 0;
          width: 0;
          background: var(--accent);
        }

        .volume {
          display: flex;
          align-items: center;
          gap: 16px;
          min-height: 48px;
          padding: 0 12px;
          color: var(--ink-muted);
        }

        .volume input[type="range"] {
          flex: 1;
          min-width: 0;
          height: 32px;
          margin: 0;
          accent-color: var(--accent);
        }

        /* Camera card */

        .camera {
          aspect-ratio: 16 / 9;
        }

        .camera img {
          display: block;
          width: 100%;
          height: 100%;
          object-fit: cover;
        }

        .camera img[src=""] {
          visibility: hidden;
        }

        .camera figcaption {
          position: absolute;
          inset: auto 0 0 0;
          display: flex;
          align-items: center;
          gap: 12px;
          padding: 40px 16px 14px;
          background: linear-gradient(transparent, rgb(0 0 0 / 0.55));
          color: #ffffff;
          font-size: 14px;
          font-weight: 500;
        }

        /* Sheets: popups from the bottom */

        .sheet {
          position: fixed;
          inset: auto 0 0 0;
          width: 100%;
          max-width: 640px;
          max-height: 88vh;
          margin: 0 auto;
          padding: 8px 24px calc(32px + var(--balm-inset-bottom, 0px));
          border: 0;
          border-radius: 28px 28px 0 0;
          background: var(--sheet);
          color: var(--ink);
          overflow: auto;
          overscroll-behavior: contain;
        }

        .sheet::before {
          content: "";
          display: block;
          width: 32px;
          height: 4px;
          margin: 8px auto 16px;
          border-radius: 2px;
          background: var(--ink-faint);
          opacity: 0.4;
        }

        .sheet:popover-open {
          animation: sheet-in 280ms cubic-bezier(0.2, 0, 0, 1);
        }

        .sheet::backdrop {
          background: var(--scrim);
        }

        @keyframes sheet-in {
          from {
            translate: 0 48px;
            opacity: 0;
          }
        }

        .sheet-header {
          display: flex;
          align-items: flex-start;
          gap: 16px;
          margin-bottom: 20px;
        }

        .sheet-header .text {
          flex: 1;
          min-width: 0;
          display: grid;
          gap: 2px;
          padding-top: 6px;
        }

        .sheet-header h2 {
          font-size: 22px;
          font-weight: 400;
          line-height: 28px;
        }

        .sheet-header .status {
          font-size: 14px;
          line-height: 20px;
        }

        .close {
          display: grid;
          place-items: center;
          flex: none;
          width: 48px;
          height: 48px;
          border-radius: 50%;
          background: var(--tile);
        }

        .sheet .grid {
          display: grid;
          grid-template-columns: repeat(2, minmax(0, 1fr));
          gap: var(--gap);
        }

        .sheet .card + .card {
          margin-top: var(--gap);
        }

        .sheet h3 {
          margin: 28px 4px 12px;
          font-size: 14px;
          font-weight: 500;
          color: var(--ink-muted);
        }

        .action {
          display: block;
          min-height: 48px;
          margin: 24px auto 0;
          padding: 0 28px;
          border-radius: 24px;
          background: var(--tile);
          font-size: 14px;
          font-weight: 500;
        }

        /* A light's sheet: a tall slider that fills from the bottom, and the whites and colors it can take */

        .pill {
          position: relative;
          isolation: isolate;
          width: 136px;
          height: min(320px, 44vh);
          margin: 12px auto 0;
          border-radius: 40px;
          background: var(--tile);
          overflow: hidden;
          touch-action: none;
          -webkit-user-select: none;
          user-select: none;
          transition: background-color 200ms ease-out;
        }

        .pill[data-state="on"] {
          background: var(--yellow);
        }

        .pill > .fill {
          inset: auto 0 0 0;
          width: auto;
          height: calc(var(--level, 0) / var(--max, 255) * 100%);
        }

        .pill:not([data-state="on"]) > .fill {
          height: 0;
        }

        .pill.dragging > .fill {
          width: auto;
          height: var(--live);
        }

        .pill > .toggle {
          position: absolute;
          inset: 0;
          z-index: 1;
          display: grid;
          place-content: center;
          justify-items: center;
          gap: 8px;
        }

        .pill .icon {
          width: 32px;
          height: 32px;
        }

        .pill .status {
          font-size: 20px;
          font-weight: 500;
          line-height: 28px;
          color: var(--ink);
        }

        .swatches {
          display: flex;
          flex-wrap: wrap;
          justify-content: center;
          gap: 16px;
          margin-top: 28px;
        }

        .swatches + .swatches {
          margin-top: 16px;
        }

        .swatch {
          width: 60px;
          height: 44px;
          border-radius: 14px;
          background: var(--swatch);
          box-shadow: var(--shadow);
          transition: scale 150ms ease-out;
        }

        .swatch:active {
          scale: 0.92;
        }

        /* A thermostat's sheet: its target, a step down and a step up, and its modes */

        .dial {
          display: flex;
          align-items: center;
          justify-content: center;
          gap: 28px;
          padding: 8px 0;
        }

        .step {
          display: grid;
          place-items: center;
          flex: none;
          width: 64px;
          height: 64px;
          border-radius: 50%;
          background: var(--tile);
          transition: scale 150ms ease-out;
        }

        .step:active {
          scale: 0.92;
        }

        .target {
          min-width: 128px;
          font-size: 56px;
          font-weight: 400;
          line-height: 64px;
          text-align: center;
          font-variant-numeric: tabular-nums;
        }

        .modes {
          display: flex;
          flex-wrap: wrap;
          justify-content: center;
          gap: 8px;
          margin-top: 28px;
        }

        .mode {
          min-height: 40px;
          padding: 0 18px;
          border-radius: 20px;
          background: var(--tile);
          font-size: 14px;
          font-weight: 500;
          transition: background-color 200ms ease-out;
        }

        .mode:is([data-mode="off"][data-state="off"], [data-mode="heat"][data-state="heat"],
          [data-mode="cool"][data-state="cool"], [data-mode="heat_cool"][data-state="heat_cool"],
          [data-mode="auto"][data-state="auto"], [data-mode="dry"][data-state="dry"],
          [data-mode="fan_only"][data-state="fan_only"]) {
          background: var(--blue);
          color: var(--on-blue);
        }

        /* Readings: one line each */

        .readings {
          display: grid;
          gap: 8px;
          margin: 0;
          padding: 0;
          list-style: none;
        }

        .readings li {
          display: flex;
          align-items: center;
          gap: 16px;
          min-height: 56px;
          padding: 0 18px;
          border-radius: 18px;
          background: var(--tile);
        }

        .readings .icon {
          color: var(--ink-muted);
        }

        .readings span {
          flex: 1;
          min-width: 0;
          overflow: hidden;
          text-overflow: ellipsis;
          white-space: nowrap;
        }

        .readings strong {
          font-weight: 500;
        }

        /* Menu bar at the bottom */

        .dock {
          position: fixed;
          inset: auto 0 0 0;
          z-index: 10;
          display: flex;
          justify-content: space-around;
          padding: 12px 8px calc(16px + var(--balm-inset-bottom, 0px));
          background: var(--dock);
          box-shadow: var(--dock-shadow);
        }

        .dock a {
          display: grid;
          justify-items: center;
          gap: 4px;
          min-width: 72px;
          color: var(--ink-muted);
          font-size: 12px;
          font-weight: 500;
          line-height: 16px;
          text-decoration: none;
        }

        .dock .indicator {
          display: grid;
          place-items: center;
          width: 64px;
          height: 32px;
          border-radius: 16px;
          transition: background-color 200ms ease-out;
        }

        .dock a[aria-current="true"] {
          color: var(--accent);
        }

        .dock a[aria-current="true"] .indicator {
          background: var(--blue);
          color: var(--on-blue);
        }

        .dock a[aria-current="true"] .icon-home {
          --icon: var(--icon-home-on);
        }

        @media (prefers-reduced-motion: reduce) {
          :root {
            scroll-behavior: auto;
          }

          .sheet:popover-open {
            animation: none;
          }

          .fill {
            transition: none;
          }
        }
    """.trimIndent().replace("/* ICONS */", ICON_CSS)

    val SCRIPT = """
        // Home script: the parts of the Home style that move. Each function stands on its own.

        // A finger dragged across a light's tile, or up and down the slider in its sheet, sets its brightness as it
        // goes; Home Assistant hears of it a few times a second. Holding a tile opens its sheet once the finger lifts.
        // A plain tap stays a tap.
        function followFingers() {
          const HOLD = 420;
          const SLOP = 8;
          let gesture = null;

          const sheetOf = (surface) => {
            const id = surface.dataset.sheet;
            const module = surface.closest("[data-module]");
            return (module && module.querySelector("#" + CSS.escape(id))) || document.getElementById(id);
          };

          const open = (surface) => {
            const sheet = sheetOf(surface);
            if (!sheet || sheet.matches(".balm-popover-open")) return;
            if (!sheet.showPopover) return sheet.classList.add("balm-popover-open");
            if (!sheet.matches(":popover-open")) sheet.showPopover();
          };

          // The tap that ends a drag or a hold is not one.
          const swallowClick = () => {
            const swallow = (event) => {
              event.stopPropagation();
              event.preventDefault();
            };
            addEventListener("click", swallow, { capture: true, once: true });
            setTimeout(() => removeEventListener("click", swallow, { capture: true }), 400);
          };

          const arm = (held) => {
            if (gesture !== held || held.moving) return;
            held.armed = true;
            held.surface.classList.add("held");
          };

          addEventListener("pointerdown", (event) => {
            if (!event.isPrimary || event.button > 0) return;
            const surface = event.target.closest && event.target.closest("[data-drag], [data-sheet]");
            if (!surface) return;
            const held = {
              surface,
              input: surface.hasAttribute("data-drag") ? surface.querySelector("input[type=range]") : null,
              pointer: event.pointerId,
              x: event.clientX,
              y: event.clientY,
            };
            gesture = held;
            if (surface.dataset.sheet) held.timer = setTimeout(() => arm(held), HOLD);
          });

          addEventListener("contextmenu", (event) => {
            if (gesture && gesture.surface.contains(event.target)) {
              event.preventDefault();
              if (gesture.surface.dataset.sheet) arm(gesture);
            }
          });

          addEventListener("pointermove", (event) => {
            const held = gesture;
            if (!held || event.pointerId !== held.pointer || held.armed) return;
            const dx = event.clientX - held.x;
            const dy = event.clientY - held.y;
            const vertical = held.surface.dataset.drag === "y";
            if (!held.moving) {
              if (Math.hypot(dx, dy) < SLOP) return;
              clearTimeout(held.timer);
              if (!held.input || (vertical ? Math.abs(dy) < Math.abs(dx) : Math.abs(dx) < Math.abs(dy))) {
                gesture = null;
                return;
              }
              held.moving = true;
              held.from = Number(held.input.value);
              held.surface.setPointerCapture(event.pointerId);
              held.input.focus({ preventScroll: true });
              held.surface.classList.add("dragging");
            }
            const input = held.input;
            const box = held.surface.getBoundingClientRect();
            const min = Number(input.min);
            const max = Number(input.max);
            const step = Number(input.step) || 1;
            const moved = vertical ? -dy / box.height : dx / box.width;
            const value = Math.min(max, Math.max(min, Math.round((held.from + moved * (max - min)) / step) * step));
            const share = (value - min) / (max - min);
            held.surface.style.setProperty("--live", share * 100 + "%");
            const status = held.surface.querySelector("[data-brightness]");
            if (status && value > 0) status.dataset.on = percent(Math.max(0.01, share));
            if (String(value) !== input.value) {
              input.value = value;
              held.changed = true;
              input.dispatchEvent(new Event("input", { bubbles: true }));
            }
          });

          const finish = (event) => {
            const held = gesture;
            if (!held || event.pointerId !== held.pointer) return;
            gesture = null;
            clearTimeout(held.timer);
            held.surface.classList.remove("held");
            if (held.armed) {
              swallowClick();
              // After the lift, so that the lift does not close the sheet again.
              setTimeout(() => open(held.surface));
            } else if (held.moving) {
              if (held.changed) held.input.dispatchEvent(new Event("change", { bubbles: true }));
              held.input.blur();
              held.surface.classList.remove("dragging");
              swallowClick();
            }
          };
          addEventListener("pointerup", finish);
          addEventListener("pointercancel", finish);
        }

        // Lights say how bright they are while they are on.
        function showBrightness() {
          for (const status of document.querySelectorAll("[data-brightness]")) {
            const id = status.dataset.brightness;
            const on = status.dataset.on;
            const show = () => {
              if (status.closest(".dragging")) return;
              const brightness = ha.attr(id, "brightness");
              status.dataset.on = typeof brightness === "number" && brightness > 0 ? percent(Math.max(0.01, brightness / 255)) : on;
            };
            show();
            ha.on(id, show);
          }
        }

        // Readings in the numbers of the page's language, such as 21,5 °C in German.
        function showReadings() {
          for (const line of document.querySelectorAll("[data-reading]")) {
            const id = line.dataset.reading;
            const show = () => {
              const value = ha.state(id);
              if (value === undefined || value === "" || Number.isNaN(Number(value))) return;
              const unit = ha.attr(id, "unit_of_measurement");
              line.textContent = decimal(Number(value)) + (unit ? (unit === "%" ? "" : " ") + unit : "");
            };
            show();
            ha.on(id, show);
          }
        }

        // "2 on" on a chip or under a heading, or what it says when none is.
        function countOn() {
          for (const line of document.querySelectorAll("[data-count]")) {
            const ids = line.dataset.count.split(" ").filter(Boolean);
            const show = () => {
              const on = ids.filter((id) => ha.state(id) === "on").length;
              line.textContent = on ? (line.dataset.countText || "").replace("{n}", on) : line.dataset.countNone || "";
            };
            show();
            ha.on(ids, show);
          }
        }

        // A thermostat says its mode and the temperature in the room; its target moves at once with each step, and
        // Home Assistant hears of it once the steps stop.
        function showClimate() {
          for (const line of document.querySelectorAll("[data-climate]")) {
            const id = line.dataset.climate;
            const names = JSON.parse(line.dataset.modes || "{}");
            const show = () => {
              const now = ha.attr(id, "current_temperature");
              const parts = [names[ha.state(id)] || ""];
              if (typeof now === "number") parts.push(decimal(now) + "°");
              line.textContent = parts.filter(Boolean).join(" · ");
            };
            show();
            ha.on(id, show);
          }
          for (const button of document.querySelectorAll("[data-mode]")) {
            const id = button.dataset.entity;
            const show = () => button.setAttribute("aria-pressed", String(ha.state(id) === button.dataset.mode));
            show();
            ha.on(id, show);
          }
          for (const dial of document.querySelectorAll("[data-dial]")) {
            const id = dial.dataset.dial;
            const shown = dial.querySelector("[data-target]");
            let wanted = null;
            let timer = 0;
            const show = () => {
              const target = wanted === null ? ha.attr(id, "temperature") : wanted;
              shown.textContent = typeof target === "number" ? decimal(target) + "°" : "–";
            };
            for (const button of dial.querySelectorAll("[data-step]")) {
              button.addEventListener("click", () => {
                const from = wanted === null ? ha.attr(id, "temperature") : wanted;
                if (typeof from !== "number") return;
                const step = ha.attr(id, "target_temp_step") || 0.5;
                const low = ha.attr(id, "min_temp") ?? -Infinity;
                const high = ha.attr(id, "max_temp") ?? Infinity;
                wanted = Math.min(high, Math.max(low, Math.round((from + step * Number(button.dataset.step)) / step) * step));
                wanted = Number(wanted.toFixed(2));
                show();
                clearTimeout(timer);
                timer = setTimeout(() => {
                  const temperature = wanted;
                  ha.call("climate.set_temperature", { temperature }, { entity_id: id }).finally(() => {
                    if (wanted === temperature) wanted = null;
                    show();
                  });
                }, 700);
              });
            }
            show();
            ha.on(id, show);
          }
        }

        // A scene or script tile lights up for a moment when it starts.
        function confirmStarts() {
          document.addEventListener("click", (event) => {
            const tile = event.target.closest && event.target.closest(".tile.scene");
            if (!tile) return;
            tile.classList.add("started");
            clearTimeout(tile.startedTimer);
            tile.startedTimer = setTimeout(() => tile.classList.remove("started"), 1200);
          });
        }

        // The player's timeline moves on while it plays.
        function moveTimelines() {
          const bars = document.querySelectorAll("[data-progress]");
          if (!bars.length) return;
          const tick = () => {
            for (const bar of bars) {
              const player = ha.entity(bar.dataset.progress);
              const attributes = player ? player.attributes : {};
              const duration = attributes.media_duration;
              let position = attributes.media_position;
              if (typeof duration !== "number" || duration <= 0 || typeof position !== "number") {
                bar.style.width = "0";
                continue;
              }
              if (player.state === "playing" && attributes.media_position_updated_at) {
                position += (Date.now() - Date.parse(attributes.media_position_updated_at)) / 1000;
              }
              bar.style.width = Math.max(0, Math.min(1, position / duration)) * 100 + "%";
            }
          };
          tick();
          setInterval(tick, 1000);
        }

        // Camera pictures renew every ten seconds while the page is in view.
        function renewCameras() {
          const pictures = document.querySelectorAll("img[data-camera]");
          if (!pictures.length) return;
          setInterval(() => {
            if (document.hidden) return;
            for (const picture of pictures) {
              const source = ha.attr(picture.dataset.camera, "entity_picture");
              if (source) picture.src = source + (source.includes("?") ? "&" : "?") + "frame=" + Date.now();
            }
          }, 10000);
        }

        // Today's date under the page's title.
        function showToday() {
          const line = document.querySelector("[data-today]");
          if (!line) return;
          const options = { weekday: "long", day: "numeric", month: "long" };
          line.textContent = new Intl.DateTimeFormat(document.documentElement.lang || undefined, options).format(new Date());
        }

        // The menu bar scrolls to its section and marks the one in view.
        function followMenu() {
          const links = Array.from(document.querySelectorAll(".dock a[href^='#']"));
          if (!links.length) return;
          const target = (link) => document.getElementById(link.getAttribute("href").slice(1));
          const mark = (current) => links.forEach((link) => link.setAttribute("aria-current", String(link === current)));
          for (const link of links) {
            link.addEventListener("click", (event) => {
              const section = target(link);
              if (!section) return;
              event.preventDefault();
              if (link === links[0]) scrollTo({ top: 0 });
              else section.scrollIntoView({ block: "start" });
              mark(link);
            });
          }
          const pick = () => {
            let current = links[0];
            for (const link of links) {
              const section = target(link);
              if (section && section.getBoundingClientRect().top < innerHeight * 0.4) current = link;
            }
            if (innerHeight + scrollY >= document.documentElement.scrollHeight - 2) current = links[links.length - 1];
            mark(current);
          };
          let pending = false;
          addEventListener("scroll", () => {
            if (pending) return;
            pending = true;
            requestAnimationFrame(() => {
              pending = false;
              pick();
            });
          }, { passive: true });
          pick();
        }

        function percent(share) {
          return new Intl.NumberFormat(document.documentElement.lang || undefined, { style: "percent" }).format(share);
        }

        function decimal(value) {
          return new Intl.NumberFormat(document.documentElement.lang || undefined, { maximumFractionDigits: 1 }).format(value);
        }

        followFingers();
        showBrightness();
        showReadings();
        countOn();
        showClimate();
        confirmStarts();
        moveTimelines();
        renewCameras();
        showToday();
        followMenu();
    """.trimIndent()
}
