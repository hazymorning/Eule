<picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/logo-dark-muted.svg"><img src="docs/assets/logo-light.svg" width="200" alt="Malu"></picture>

Malu is a free, open-source Android app for Home Assistant dashboards. Anyone who wants a Home Assistant dashboard the way they like it usually ends up with a lot of custom cards, plugins and themes. A Malu dashboard is made of modules, and a module is good old HTML and its friends. Malu connects the modules to the devices in the home and manages them. So in the end the dashboard is just a web page that loads fast and looks exactly the way it's supposed to, and if something is missing, it's easy to add.

<a href="https://github.com/hazymorning/Malu/releases/latest"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/download-dark-aubergine.svg"><img src="docs/assets/download-light.svg" width="236" alt="Download for Android"></picture></a><br>
<sub>Only needed for the [installation](#installation).</sub>

<br>

<p>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/screens-dark.webp">
    <img src="docs/assets/screens-light.webp" alt="The dashboard that comes with Malu: home, a room, editing favorites and the settings" width="100%">
  </picture>
</p>

The picture shows the dashboard that comes with Malu, which sets itself up automatically from the areas and devices in Home Assistant. It's a remix of Origami, Google Home and a few others and can simply be used as it is. But because it's still just a web page, it can also be changed or replaced completely, for example by one written by an AI from an image, one shared by someone else, or one built from scratch.

## But... Why?

The idea comes from years of building dashboards out of Home Assistant cards. One result of that is [Origami](https://github.com/hazymorning/origami), which tries to keep everything as clean as possible and to get by with as few extras as possible. But even that got pretty complicated, because with cards, a dashboard that's supposed to look and feel a certain way turns into a series of workarounds. Origami even has an extra card that is mostly there to hide the Home Assistant header without a flicker.

And at least in this household, after all that effort the result is still a bit slow and feels like a compromise, and waiting for it to load just to turn on a light gets pretty annoying after a while. This kind of itched. A web page, on the other hand, can be laid out and styled directly, and because it's stored on the phone, it's fast as well.

At home it looks like this:

| | Dashboard in the Home Assistant app | Malu |
|---|---|---|
| Opening* | 2.4 s | 0.9 s |
| Made of | Cards, often with custom cards, plugins and themes | Modules in plain HTML and CSS |
| Something of your own | A card that can do it | HTML that does it |

<sub>* From the tap until the dashboard is complete. Same phone, same Home Assistant, average of three openings.</sub>

## More

<details>
<summary><b>Features</b></summary>

<br>

- A complete dashboard, built from your areas and devices
- Ready-made modules for lights, climate, media, cameras and more
- Rearrange, hide or edit modules right on the dashboard
- Code editor with a live preview and suggestions for your entities
- A template for AI chats, so an AI can write modules for you
- Share and import modules as files, or back up everything at once
- Works with a local address at home and a remote one when you're out
- Your own fonts
- Light and dark mode
- English and German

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

Everything else the format can do is described in the AI template, which you can copy in the settings.

</details>
<details>
<summary><b>Requirements</b></summary>

<br>

Android 10 or newer and a Home Assistant server. The dashboard runs in Android System WebView, which should be up to date.

</details>
<a id="installation"></a>
<details>
<summary><b>Installation</b></summary>

<br>

You can download the APK from the [latest release](https://github.com/hazymorning/Malu/releases/latest). When you open the app for the first time, it looks for Home Assistant on your network and lets you sign in. After that you can start with the ready-made dashboard or with an empty one. Updates can be installed from within the app.

</details>
<details>
<summary><b>Privacy</b></summary>

<br>

The app connects to your Home Assistant and to GitHub, where it checks for updates. It does that when the app starts, which you can turn off, or when you check yourself in the settings. If your dashboard loads pictures, fonts or scripts from the internet, the servers they come from see your IP address. The AI template is only copied to the clipboard when you tap it, and it lists your devices but not their current states. There are no ads, no analytics and no crash reports. More in [PRIVACY.md](PRIVACY.md).

</details>
<details>
<summary><b>Security</b></summary>

<br>

A dashboard can run scripts and control your home, so you should only import modules and scripts you trust. Actions that could unlock a door, disarm an alarm or open a cover or valve only run right after a tap and never from a script on its own. Your Home Assistant login is stored encrypted and the dashboard can't read it. Plain http is only used on networks you confirmed as your home network, and everywhere else the app needs https. Updates are only installed if they are signed with the same key as the app.

If you find a security problem, please start a [discussion](https://github.com/hazymorning/Malu/discussions) and only mention that you found one, without the details.

</details>
<details>
<summary><b>Use of AI</b></summary>

<br>

Malu is built with the help of AI. And because a module is just HTML, AI is also pretty good at writing modules, which is what the AI template in the settings is for.

</details>

<details>
<summary><b>Open source</b></summary>

<br>

Malu is free and open source and will stay that way. If you'd like to help with it, pull requests are very welcome, and so are ideas and questions in the [discussions](https://github.com/hazymorning/Malu/discussions). It's also great if you share a module or a whole dashboard that you made. For bigger changes it's best to start a discussion first, so that nobody does work for nothing.

</details>
