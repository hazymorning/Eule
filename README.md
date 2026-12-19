<picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/logo-dark-muted.svg"><img src="docs/assets/logo-light.svg" width="200" alt="Malu"></picture>

Malu is a free, open-source Android app that takes a slightly different approach to Home Assistant dashboards.

<a href="https://github.com/hazymorning/Malu/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/download-dark-aubergine.svg"><img src="docs/assets/download-light.svg" width="236" alt="Download for Android"></picture></a><br>
<sub>Only needed for the [installation](#installation).</sub>

<br>

<p>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/screens-dark.webp">
    <img src="docs/assets/screens-light.webp" alt="Screenshots: home, a room, all lights, music, the vacuum and the thermostat" width="100%">
  </picture>
</p>

The dashboard in the picture builds itself from your areas and devices and shows one of the endless ways to build one.

## But... Why?

Cards and the companion app work well if you take them as they are, but as soon as you want your own look, your own flow, or simply more speed, you end up working against them. My [Origami](https://github.com/hazymorning/origami) dashboard needs a theme and modules to restyle Bubble Card, another card just to load them, a handful of community cards, and several cards of my own for the cases where no matching solution existed. However clean I tried to keep it, it remained a patchwork, and you could feel it.

The obvious alternative was plain HTML, but that seemed worse, since one big page is hard to maintain, and cards are pieces everyone can share and build on. Except HTML doesn't have to be one big page. That was the idea behind the first prototype, which split the dashboard into modules of HTML, CSS and JavaScript that can be shared like cards but changed directly. It worked so well that the prototype grew into Malu, the app that connects those modules to Home Assistant. At least in this home, the dashboard feels much faster and more like a dedicated app.

## More

<details>
<summary><b>Features</b></summary>

<br>

- A complete dashboard, built from your areas and devices, if you don't want to start from scratch
- Ready-made modules for lights, climate, media, cameras and more
- Rearrange, hide or edit modules right on the dashboard
- Code editor with a live preview and suggestions for your entities
- Share and import modules as files, or back up everything at once
- Works with a local address at home and a remote one when you're out
- Light and dark mode, your own fonts, English and German

</details>
<details>
<summary><b>Example</b></summary>

<br>

A module that shows the kitchen light and toggles it with a tap:

```html
<button data-entity="light.kitchen" data-action="light.toggle">
  Kitchen: {{ light.kitchen }}
</button>
```

And a style that changes its color while the light is on:

```css
[data-state="on"] { background: gold; }
```

Everything else the format can do is described in the template, which you can copy in the settings.

</details>
<a id="installation"></a>
<details>
<summary><b>Installation</b></summary>

<br>

Malu needs Android 10 or newer and a Home Assistant server. The dashboard runs in Android System WebView, which needs to be version 117 or newer.

You can download the APK from the [latest release](https://github.com/hazymorning/Malu/releases/latest). When you open the app for the first time, it looks for Home Assistant on your network and lets you sign in. After that you can start with the ready-made dashboard or with an empty one. Updates can be installed from within the app.

</details>
<details>
<summary><b>Privacy</b></summary>

<br>

The app connects to your Home Assistant and to GitHub, where it checks for updates. It does that when the app starts, which you can turn off, or when you check yourself in the settings. If your dashboard loads pictures, fonts or scripts from the internet, the servers they come from see your IP address. There are no ads, no analytics and no crash reports. More in [PRIVACY.md](PRIVACY.md).

</details>
<details>
<summary><b>Security</b></summary>

<br>

A dashboard can run scripts and control your home, so you should only import modules and scripts you trust. Anything that changes something in your home only runs right after a tap on the dashboard and never from a script on its own, and the editor's preview only reads. Your Home Assistant login is stored encrypted and the dashboard can't read it. Plain http is only used on networks you confirmed as your home network, and everywhere else the app needs https. A local address with its own certificate is only trusted once you confirm its fingerprint. Updates are only installed if they are signed with the same key as the app.

If you find a security problem, please start a [discussion](https://github.com/hazymorning/Malu/discussions) and only mention that you found one, without the details.

</details>
<details>
<summary><b>Use of AI</b></summary>

<br>

Malu is built with the help of AI, but the app itself doesn't connect to any AI service. And because a module is just HTML, AI is also pretty good at writing modules, which is what the AI template in the settings is for. The template is only copied to the clipboard when you tap it, and it lists your devices but not their current states.

</details>

<details>
<summary><b>Open source</b></summary>

<br>

Malu is free and open source and will stay that way. If you'd like to help with it, pull requests are very welcome, and so are ideas and questions in the [discussions](https://github.com/hazymorning/Malu/discussions). It's also great if you share a module or a whole dashboard that you made. For bigger changes it's best to start a discussion first, so that nobody does work for nothing.

</details>
