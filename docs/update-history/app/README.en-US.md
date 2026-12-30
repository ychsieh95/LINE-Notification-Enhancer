# Update history (English — US)

[繁體中文（台灣）](README.zh-TW.md) | [Project history](../project/README.en-US.md)

This file supplies the app’s English timeline and contains only changes that affect the installed app. Repository, tooling, documentation-maintenance, test-infrastructure, and coding-agent changes belong in ../project/README.en-US.md. Both Gradle and SDK builds bundle this app history locally. Rebuild and reinstall after editing.

Use `## VERSION (YYYY-MM-DD)` for release groups, newest release first (one group per version), for example `## alpha 1.1 (2026-10-31)`. Use `### Change title` for cards, followed by plain-text paragraphs. Blank lines separate paragraphs; other Markdown formatting is not rendered. Sort change titles alphabetically in English within each version, and mirror that order in README.zh-TW.md. Keep versions, release dates, and changes consistent across languages. Unsupported app languages use English. Dates appear only in version release headings, not in individual change titles. The installed version entry must match version.properties. A single upcoming version may appear first with `Unreleased` instead of a release date. Release files are archived separately from later local development builds.

## 1.2.12 (2026-12-30)

### Technology and Lovebirds themes

In Control center → Appearance, choose Classic, Technology, or Lovebirds. Classic keeps your current colors, Technology uses graphite and ice blue with a circuit-board background and outlined cards, and Lovebirds uses warm cream, peach, and leaf green with rounded cards. In Lovebirds, Caibi and Doubi appear in the theme picker and when Conversations is empty. They can also fly or perch at random positions in the backgrounds of Conversations, chat previews, and settings, with front, side, and rear views. They sometimes land on the upper edge of an option menu or peek around a corner. When Android animations are off, the birds stay still. Each theme supports the system appearance, Light, and Dark. The theme choice is saved on this device.

## 1.2.11 (2026-12-28)

### Drag to change the call button order

Under Button order on LINE calls, you can now drag Decline, Ignore, or Answer left or right to move it. Tap to choose from the list of all six orders as before.

### Swipe to answer, decline, or ignore LINE calls

Answer, Decline, and Ignore on the full-screen call screen are now swiped up by default instead of tapped. To change this, open LINE calls in Control center and select Swipe up, Swipe to center, or Tap under Button gesture. With either swipe, an accidental touch does nothing, and sliding back before letting go cancels.

With Swipe up, drag Answer, Decline, or Ignore up and let go. With Swipe to center, drag a button to the circle in the middle and let go once the circle lights up. Answer and Decline swipe in from the sides that Button order gives them, and Ignore swipes up from below.

To keep tapping the buttons as before, select Tap. The buttons on the call pop-up are always tapped, and screen readers activate the buttons without a swipe. App settings backups include this choice, so earlier versions of the app cannot read new backups.

On a short screen, the caller’s picture on the full-screen call screen now shrinks, or is left out, so the buttons stay visible. In landscape, the caller and the buttons are side by side.

## 1.2.10 (2026-12-26)

### Accessible notification controls

Screen reader users can now find the Move up and Move down actions on notification button handles. Opening the quick notification mode menu no longer moves screen reader focus back to the first choice after the animation.

### Clearing sticker images

Clearing all previews now removes cached stickers even when the notification service is unavailable. Downloads started before you clear previews or turn off Sticker images can no longer put those images back in the cache.

### Expired previews leave device storage sooner

When auto-clear is on for message previews, expired text is now also removed from the saved previews on the device during the periodic cleanup. Previously, it could stay there until the next message arrived or you opened the app.

### Faster message loading and search

Long conversations load and import faster, especially with the message limit set to Unlimited. Searching conversations makes fewer copies of previews and skips repeated scans of saved avatars. Swipe previews and the pattern unlock screen use less temporary memory when drawing.

### Faster notification replacement

The app reuses unchanged Android conversation shortcuts and saves avatars in the background. It also loads saved previews when the notification listener is idle. This reduces the time LINE’s original notification may appear before the enhanced notification replaces it. Android can still show the original briefly.

### Fewer writes to device storage

The app now saves message previews only when they have changed. Previously, it saved all of them again each time the conversation list refreshed, including for every letter typed in search.

The app also skips saving a conversation picture again when it has not changed.

### Lower message limits take effect on disk

Lowering the message limit now removes older previews from local storage immediately. Raising the limit again and restarting the app could previously bring them back.

### Older backups preserve more settings

Importing an older backup now keeps your notification buttons, app icon, pinned and hidden conversations, and notification modes remembered before muting when the backup lacks those settings.

### Quieter settings import

When you import app and conversation settings together, the app now applies the icon, layout, and conversation controls in one quiet update to each visible notification.

## 1.2.9 (2026-12-23)

### More settings in backups

App settings backups now also include the LINE calls settings, Sticker images, the sort order of conversations and of messages, and the screenshot settings. If a backup would turn on Sticker images, which uses the network, the import confirmation explains it first. Older backups can still be imported and leave these settings unchanged, but earlier versions of the app cannot read new backups.

### Reset shows hidden conversations again

Reset per-chat controls now also unhides hidden conversations, as the confirmation explains. Previously, they stayed hidden but lost their saved names, so they could appear as Saved conversation.

### Same sticker in several conversations

When several conversations receive the same new sticker while its image is still downloading, the notifications of all of them now show the image. Previously, only the first one did, and the others kept showing text.

## 1.2.8 (2026-12-20)

### App lock

You can now lock the app with a 6-digit PIN or a pattern, and unlock it with a fingerprint or face on Android 9 and later. App lock is off by default. Turn it on in Control center, Storage & privacy, App lock, and use Ask to unlock again to choose how long you can be away before the app locks: every time you leave, after 1, 5, 15, or 30 minutes, after 1 hour, or after a custom time of up to one day.

While the app is locked, its pages stay hidden, including in recent-app previews. Notifications and incoming call screens are not locked. After 5 wrong attempts, each further attempt needs a longer wait, from 30 seconds up to 15 minutes.

The app keeps only a salted hash of your PIN or pattern, which cannot be recovered if you forget it: without fingerprint or face unlock, the only way back in is to clear the app’s data in Android settings. Backups do not include the lock. On Android 12 and earlier, App lock also blocks screenshots of the app.

## 1.2.7 (2026-12-19)

### Full-screen call screen by default

When call pop-ups are on, LINE calls on the lock screen now use the full-screen call screen unless you have chosen Notification. On Android 14 and later, full-screen notifications need your permission: LINE calls shows a link to allow them, and until you do, calls appear as notifications. You can change this under On the lock screen in LINE calls.

### Support development in App information

Support development has moved from App settings to App information in the Control center, between Report or suggest and About, because it is not a setting.

## 1.2.6 (2026-12-19)

### Four contribution amounts

Support development now lets you choose how much to contribute: buy the developer a drink, a coffee, or a meal, or give super support. Each amount shows its price from Google Play in your currency, and checkout opens only when you tap one. Contributing is still optional and unlocks nothing, and you can contribute again at any time.

### Support development availability

Support development now asks Google Play for the contribution products that are set up there. Earlier versions asked for a product that did not exist, so they always showed that contributions are unavailable. If only some amounts are available, the page shows those. Privacy describes the amounts.

## 1.2.5 (2026-12-19)

### Button label layout

Try again in Support development now stays on one line when there is room, instead of wrapping onto two lines. Buttons whose label changes, including Send message in Report or suggest, now keep their icon and label centered.

### One card for missing notification access

While notification access is missing, Conversations and the Control center now each show one Notification access needed card with your setup progress, instead of also showing a Finish setup card that opened the same Permissions page. Finish setup still appears when another required permission is missing or processing is paused before setup is complete.

### Support development in App settings

Support development has moved from the end of About to its own page, under App settings in the Control center. The app now asks Google Play for the price when you open that page, and opening About no longer contacts Google Play. Privacy describes the new location.

### Try again keeps the page in place

Tapping Try again in Support development no longer moves the page. The message that contributions are unavailable now stays in place while the price loads again.

## 1.2.4 (2026-12-18)

### Conversation option explanations

In a conversation's options, Pin to top and Hide from Conversations now show only their names and switches, so the sheet is shorter. Tap the ? button beside either switch to read what it does.

### Group initials on notifications

Enhanced notifications for a group now show the group's colored initial, the first character of its name, as their picture, matching the group in the conversation list, instead of Android's default group picture.

### Group member pictures

In a group conversation, each message now shows its sender's LINE picture beside it, in the app and on enhanced notifications that use Android's conversation layout. Members without a picture in LINE's notification keep their colored initial, and so do OpenChat members, because LINE's OpenChat notifications include no member pictures. In the conversation list, OpenChats now show their own picture, while groups keep showing their colored initial, because LINE's notifications show a group's latest sender rather than the group's own picture. Member pictures follow Message preview storage like conversation pictures, and are deleted with their conversation. Privacy and Message preview storage now mention them.

### LINE chat types

The app now tells one-to-one chats, groups, and OpenChats apart by the chat type LINE includes in its notifications, instead of only by how the notification is laid out. Groups that LINE does not mark as group conversations for Android, such as a group without a name, are now always recognized as groups. When a notification does not include LINE's chat type, the app recognizes the chat by its layout as before. The app reads only the type and does not keep LINE's chat identifier.

## 1.2.3 (2026-12-14)

### Open in LINE closes the notification shade

Tapping Open in LINE on an enhanced notification now closes the notification shade and brings the conversation in LINE to the front, as tapping the notification itself does, instead of leaving the notification shade open.

## 1.2.2 (2026-12-13)

### Control center groups

The Control center now lists Notifications, LINE calls, and Conversation list in their own Notifications & conversations group. Appearance, Storage & privacy, Backup & data, and Permissions follow under App settings, above App information. The status, switch, suggestion, and setup cards above the first group now leave the same space before it as the groups leave between each other.

### Hidden lovebirds in About

Tap the app icon in About seven times in a row to meet two lovebirds, one green and one yellow, perched together on a branch under it. They breathe, blink, and look around, and now and then lean in together and smile as a heart rises between them. Left alone, either bird dozes off after a while that varies each time, with its eyes shut and Zs drifting up, and now and then either awake bird shuffles over and nips the other, which flinches and wakes up if it was asleep. Tap either bird to make it happy: it bounces, flaps its wings, and smiles with little hearts, and wakes up first if it was asleep. With animations turned off in Android, they sit still side by side, smiling.

### Hide conversations

You can now hide a conversation from Conversations without deleting it. Choose Hide in Show actions, turn on Hide from Conversations in the conversation's options, or set a swipe direction or long press to Hide or unhide under Swipe and long press in Control center → Conversation list. A hidden conversation leaves the list and the filter counts. While any conversation is hidden, a Hidden conversations row at the end of the list shows how many, and Sort and view always has a Hidden conversations link. Either opens Hidden conversations, which lists only hidden conversations with its own search and no filter chips; read or unhide them there, and press Back to return to Conversations with its search, filter, and place kept. Hiding changes only the list: the conversation's notifications are still enhanced as before. Backups now keep which conversations are hidden, and backups from earlier versions import with every conversation shown.

### Open source license in About

About now has an Open source section. It explains that Notification Enhancer for LINE is free software released under the GNU Affero General Public License v3.0, which lets you use, study, share, and change it and comes with no warranty. View license opens the license text on the GNU website, and View source code opens the app’s source code on GitHub.

### Reconnect to notifications after the phone stops the app

When the phone stops the app in the background, for example to free memory, some phones, including Samsung phones, do not reconnect it to notifications, so LINE messages stopped being enhanced even though notification access was still on. The app now checks in the background about every 15 minutes, or less often while the phone is idle, and reconnects to notifications when this has happened, and opening the app reconnects it right away. Enhancement then resumes, and LINE messages still on screen are enhanced immediately, without turning notification access off and on.

Permissions now also shows the steps for your phone’s own battery manager, so the phone is less likely to stop the app in the first place: Never sleeping apps on Samsung, Autostart and battery saver on Xiaomi, Redmi, and POCO, Auto launch and background activity on OPPO, realme, and OnePlus, High background power use on vivo and iQOO, and App launch on Huawei and Honor. Review settings opens Battery settings on Samsung and this app’s App info on the other phones. Other phones keep the general Manufacturer battery settings item, which no longer mentions only Samsung.

### Send a message from Report or suggest

Report or suggest now has a form where you enter your email, a subject, and a message, and optionally your name, and tap Send message to send them to the developer, without opening a browser or email app. Include app version, on by default, adds the app version to help with problem reports, and Include device info, off by default, adds your phone’s model, OS version (such as One UI 9.0), Android version, and API level only if you turn it on. The form checks that email, subject, and message are filled in before sending, keeps the Send button busy while it works, and then confirms that the message was sent or explains why it was not, with Send e-mail instead to open an email with what you wrote. Nothing goes online until you tap Send message: the message travels over HTTPS to holey.cc, which forwards it to the developer through Telegram and does not save it. The website contact form and email address are still listed under Other ways to reach us, and Privacy now describes this network use.

### Sheet buttons above the navigation bar

On phones with 3-button navigation, such as many Samsung, Xiaomi, OPPO, and OnePlus phones, the buttons at the bottom of a sheet, such as Cancel and Open settings, sat under the navigation bar, so tapping their lower half pressed Back or Home instead. Sheets now leave room for the navigation bar and still reach the bottom edge of the screen, and a sheet taller than the screen still stops below the status bar.

### Smoother appearance and language changes

Choosing a different appearance mode, accent color, or language now cross-fades the page into its new look instead of flashing while it is rebuilt, and the sections no longer replay their entrance animation. Pages opened earlier change the same way when you return to them. The page also keeps its top bar correct after the change: when it was scrolled, the compact title and the bar background stay in place instead of the large title showing under the status bar.

### Steadier notification mode changes in a conversation

Changing Notification mode or Enhance this conversation inside a conversation now updates the settings card in place, together with its pinned one-line summary. The card no longer flashes, and the messages no longer jump back to the top for a moment, while the page refreshes.

### Sticker images in conversation previews

With Sticker images on, a sticker in a conversation preview now shows as the sticker image, without a bubble and with its time beside it, instead of LINE's text such as “Mina sent a sticker.” If the image has not been downloaded yet, the preview shows the text, downloads the image, and then replaces the text with it. With Sticker images off, or when the download fails, the text stays. The conversation list still shows LINE's text for the latest message, and searching a conversation still finds stickers by that text. The Sticker images explanation now mentions conversation previews.

### Support development

About now ends with Support development, an optional one-time contribution through Google Play. Every feature stays free, and contributing unlocks nothing. The section shows the contribution’s price from Google Play in your currency, and Contribute opens Google Play checkout only when you tap it. You can contribute again later. If Google Play billing or the contribution is unavailable, the section says so and offers Try again. After checkout, it thanks you once the payment completes, or explains that Google Play will notify you when a pending payment’s status changes. A pending payment that completes later is finished the next time you open the app. Privacy now describes what Google Play receives, and the On-device processing summary in About now also mentions Report or suggest and Support development. When a contribution completes while About is open, the two lovebirds fly into the section, bow and say thank you, bounce with little hearts, and fly off together. With animations turned off, they appear as a still picture instead.

## 1.2.1 (2026-12-08)

### Call button order

With Pop up LINE calls when LINE’s pop-ups are off turned on, LINE calls has a new Button order setting below On the lock screen, since the lock screen choice decides where the order applies. It shows the current order as small round call buttons, and tapping it lists all six left-to-right orders of Decline, Ignore, and Answer to choose from. The default stays Decline, Ignore, Answer, matching Android. The full-screen call screen and the Notification pop-up follow the chosen order. In the Notification pop-up, Ignore now sits between Decline and Answer by default, the same as on the call screen, instead of after LINE’s two buttons. When the full-screen call screen is chosen and allowed, Android’s call-style pop-up still keeps Decline on the left and Answer on the right, and the Button order sheet explains this. Choosing an order, or a notification mode from the conversation list, now keeps the page where it was instead of scrolling back to the top.

### Conversation avatar storage

Conversation avatars from LINE's notifications now follow Storage & privacy → Message preview storage. With Local device storage, the default, an avatar is also saved in the app's private storage, so conversations keep their pictures after the app or the phone restarts; with Memory only, avatars are kept only while the app is running. An avatar is kept only while its conversation is listed, and is deleted when the conversation is removed, when previews are cleared, or when you switch to Memory only. Avatars are never included in backups.

Groups and OpenChats now keep their own picture instead of changing to the picture of whoever sent the latest message. When LINE’s notification does not include the group’s or OpenChat’s own picture, the conversation shows its initial, and a member’s picture saved by an earlier version is removed.

### Conversation settings stay in view

In a conversation, Enhance this conversation and Notification mode now stay in view under the top bar. At the top of the messages the card is open and scrolls with them. Once it scrolls under the top bar, a single line showing the current notification mode stays pinned there; tap the line to open the card over the messages, and tap the arrow under the open card to fold it again. Scrolling back to the top shows the card again. Opening or folding the card never moves the messages, so it no longer flickers between open and folded when dragging near the top or in short conversations. Conversations too short to scroll the card away keep it open. On short screens the opened card takes at most half the screen's height and scrolls inside. Screen readers offer Show conversation settings and Hide conversation settings.

### Hint for cut-off long messages

LINE sends only the first 1,024 characters of a message in its notification, so a longer message reaches this app cut off. In the conversation view, a message of that length now ends with an ellipsis, followed by a "Full message in LINE" link in the accent color with an open icon; tapping it asks whether to open the chat in LINE, like Open chat in LINE. Notifications show the message as LINE sent it, and saved previews and backups keep it unchanged.

### Message preview storage default

Message previews are now saved in this app’s private on-device storage by default, so they survive app updates, app restarts, and device restarts until preview auto-clear removes them or you uninstall the app. In Control center → Storage & privacy → Message preview storage, Local device storage (default) is listed first, followed by Memory only, which keeps previews only until the app process stops. If you have never chosen a storage option, the app switches to Local device storage; a choice you made earlier is kept. The privacy text in the app describes the new default.

### Notification button order

You can now choose the order of the buttons on enhanced notifications. In Notifications → Buttons on notifications, drag Show Configure or Show Open in LINE by the handle at the start of its row to a new place; with a screen reader, use the handle's Move up or Move down action. Visible enhanced notifications update right away. Configure stays first by default. App-setting backups now use format v16 and keep this order; earlier backups still import and use the default order.

### Open conversations at the newest message

Opening a conversation now shows its newest message: it scrolls to the bottom when messages are sorted Oldest first, and stays at the top when they are sorted Newest first.

### Option order and default labels

The App icon page shows Icon layout before Icon color base, matching its introduction, and each color previews the chosen layout. Appearance lists System settings first, labeled (default), followed by Light and Dark. Green comes first and is labeled (default) in Accent color and Icon color base. In Sort and view on Conversations, View type lists Compact (default) first, followed by Detailed, and Sort by labels Newest first (default). A conversation's Message order lists Oldest first (default) first, followed by Newest first.

### Pin conversations to top

Turn on Pin to top in a conversation's Conversation options to keep it above the others in Conversations, whatever the sort order, or pin or unpin it at once from the list with a long press or a swipe right (see Swipe and long press actions); a short message confirms the change. Pinned conversations follow the chosen sort among themselves and show a pin beside their time; screen readers announce them as pinned. A pinned conversation stays listed after its previews are cleared, and deleting the conversation removes its pin. Backups include pins with conversation settings, and backups from earlier versions restore without them.

### Previews for list settings

In Conversation list, View type now shows Compact and Detailed as small pictures of the list, and Card while changing mode shows Float, Scroll, and Stay as short looping animations of the menu opening over the lowest card, in your theme and accent color. With Android's Remove animations on, they show still pictures instead. Tap a picture to choose it. Try it opens a page of fictional conversations that opens the real menu over the lowest card with the chosen motion, and lets you tap any mode icon to try again; nothing chosen there is saved. Once the live preview scrolls up to the top bar, a copy stays pinned under it, so you can see each change you make further down the page as you make it. It shows as many conversations as fit in half the screen's height, and always at least one, even with very large text. Drag the handle along its bottom edge to show more or fewer conversations, from one up to as many as fit in 70% of the screen; the page remembers the size you choose. Screen readers offer Show more conversations and Show fewer conversations on the handle instead. Its button collapses it to a single line with the current mode icons. The Card while changing mode section pushes it away, since that section has its own previews. Switching between Compact and Detailed no longer makes the page jump: the options stay where they were while the preview above them grows or shrinks.

### Previews kept when processing is off

Turning off Process LINE notifications no longer deletes your conversations, message previews, and avatars. The app removes its own notifications and conversation shortcuts, since it stops following LINE, but the conversation list stays as it was and new messages are added again when you turn processing back on. Previews are deleted only by Clear all previews, deleting a conversation, or Preview auto-clear.

### Quick notification mode switch

In the Compact conversation list, tap a conversation’s notification mode icon to switch it between Notification with pop-up, Notification without pop-up, and Mute without opening the conversation. The page dims, the conversation’s row lifts so you can see which chat you are changing, and a menu slides up from the bottom of the screen with the current mode checked. After you choose, the row settles back into the list and updates. Tap outside the menu or press Back to close it without a change. The icon is small, so the area around it also responds to a tap; tapping elsewhere on the row still opens the conversation. Conversations with enhancement turned off keep their icon without the menu, because notification modes apply only while enhancement is on. Screen readers announce the icon as a button with the action Change notification mode. In Control center → Conversation list, Card while changing mode chooses what happens when the menu would cover the row: Float the card above the menu (default) moves only the row up; Scroll the list, then scroll back scrolls the list until the row is above the menu and returns it to where it was when the menu closes; and Keep the card in place leaves the row where it is and names the conversation in the menu. Backups include this choice with the other app settings; new backups use format v15, which earlier app versions cannot read, and older backups keep the default.

### Redesigned app

The app has a new design built around your conversations. Conversations is now the first page, and the bottom menu with Home, Conversations, and More is gone. Its header shows whether LINE notifications are being processed, with a softly pulsing dot while the app is listening. While processing is paused, tap it to resume; when notification access is missing, tap it to open Permissions. The gear beside the title opens the new Control center. Until setup is finished, a Finish setup card shows your progress as a ring. When you scroll the list, the large Conversations title fades out before a compact title bar appears at the top, so the two titles never overlap.

The conversation list has an always-visible search field, a Sort and view button, and filter chips for each notification mode (All, Pop-up, No pop-up, Muted, and Off) with the number of conversations in each. Every conversation shows its LINE avatar when Android provides one, or a colored initial otherwise. Compact and Detailed views remain, and Detailed now shows the mode as a labeled chip.

A conversation now reads like a chat. Messages appear as bubbles under Today, Yesterday, or date labels, with only each message's time tucked into its bubble at the end of the last line; while you scroll, the date of the topmost message floats at the top once its label has scrolled away. Consecutive messages from one sender form a run with tighter inner corners and a tail on the last bubble, and in group chats the first bubble of a run shows the sender's name in their own color, with their initial beside the last. Search highlights the matching text. Enhance this conversation and a Pop-up, No pop-up, and Mute selector share one card at the top; while enhancement is off, the card explains that new messages from the chat are not captured and LINE's notifications stay as they are. Open chat in LINE stays at the bottom of the screen and steps aside while you search, and Message order and Delete conversation are under the options button.

The gear on Conversations opens the Control center. A status line under the title shows whether LINE notifications are being processed, and becomes a colored card only when processing is paused or notification access is missing. Process LINE notifications and Replace original notifications follow on their own card, with the suggestion to turn off LINE's own pop-ups below them, and a Finish setup card appears only while a required permission is missing. Settings then lists each category with its current state, starting with what the app does to notifications and ending with your data: Notifications, LINE calls, Conversation list, Appearance, Storage & privacy, Backup & data, and, once setup is complete, Permissions. On the Notifications page, Show sticker images and Duplicate message filter have their own sticker and stacked-message icons, and the Notifications row in the Control center says Show sticker images while sticker images are on. App information lists Update history first, then Privacy, Report or suggest, and About, after Features. Language is now in Appearance, and the Appearance row in the Control center shows the language after the theme and accent color, as System language when it follows the device. Message limit, Message preview storage, Preview auto-clear, and Screen privacy are in Storage & privacy. Duplicate message filter, Notification auto-clear, and Notification sound & lock screen are under Delivery in Notifications. Reset per-chat controls and Clear all previews are in Backup & data. The in-app help and privacy text use the new locations.

Every page has a large title that turns into a compact title in a floating bar as you scroll. Choices are shown visually: Appearance previews each theme as a small phone and each accent as a color swatch, the app icon and notification layout pickers use selectable tiles, and LINE calls shows the lock screen options as two tiles. Conversation list settings have one live preview of fictional conversations that follows every choice, including the view type. Dialogs open as sheets that reach the bottom edge of the screen, with the main action as a filled button, and their option lists share the quick notification mode menu's margins, with a fully rounded highlight on the selected option. Choosing an option applies it and closes the sheet, so these sheets have no Cancel button; a sheet where you type a number saves with Save, and explanations close with Got it; Delete conversation? still shows the conversation's name and what deleting changes, with Cancel and a red Delete. Switches, buttons, and selectors share one consistent style.

Each accent color now tints the whole app, including the page background, cards, text, and highlights, in both the light and dark themes, and the dark theme uses deep tinted surfaces instead of plain gray. The full-screen call screen has a matching look, with the caller's avatar inside a pulsing ring.

On screens at least 720 dp wide, such as tablets and phones in landscape, Conversations shows the list and the open conversation side by side, and sheets appear as centered cards. Pages stop growing past a comfortable reading width, buttons wrap long labels at large text sizes, and animations follow Android's Remove animations setting.

### Suggestion and warning boxes

Suggestions and warnings now share one style: a rounded box with an icon and a short bold title, the explanation below, and a small action link when there is something to open. Suggestions use your accent color and warnings use amber. The Unlimited message limit warning in Storage & privacy now has the title Unlimited is on. In a conversation set to Notification without pop-up, the tip to turn off pop-ups for LINE becomes a Suggested box with Open settings. Under On the lock screen in LINE calls, the full-screen call screen notice becomes a Permission needed warning with an Allow full-screen notifications link.

### Swipe and long press actions

Swipe a conversation sideways in Conversations to act on it: by default, swiping right pins or unpins it and swiping left deletes it. A colored layer with the action's icon and name shows behind the row as it moves; release once the icon grows, or flick the row, and the action runs. A shorter swipe springs back without doing anything, and scrolling up and down works as before.

Under Swipe and long press in Control center → Conversation list, choose what each swipe direction and a long press do: Pin or unpin, Mute or unmute, Change notification mode, Turn enhancement on or off, Open in LINE, Dismiss notification, Clear previews, Delete conversation, or Show actions, and Off for a swipe direction. A small sketch beside each swipe direction shows its color and icon, the Long press row has a new hand icon, and Try it lets you swipe and hold fictional conversations without changing anything. Backups include these choices with app settings.

Mute or unmute mutes a conversation and returns a muted one to the mode it had before; backups keep that earlier mode with conversation settings. Change notification mode lifts the row and opens the quick notification mode menu, as tapping its mode icon does. Mute and mode changes apply only while enhancement is on, so those swipes do not move a conversation with enhancement off, and a long press set to one of them shows actions there instead. Turn enhancement on or off changes the conversation's Enhance this conversation switch. Dismiss notification removes the conversation's enhanced notification from the notification shade and changes nothing else. Clear previews removes the messages captured from one conversation and its enhanced notification but keeps its settings, after asking first. Open in LINE asks first, as the Open in LINE button does, since opening the conversation may mark its messages as read. A short message confirms each change.

Undo instead of asking is on by default: a delete from a swipe, long press, or button removes the conversation at once, with Undo at the bottom of the screen for a few seconds, or longer when Android's accessibility settings ask for more time. Turn it off to have such a delete ask first, where Cancel slides the row back. Turn on Buttons on a short swipe to have a shorter swipe stop the row partway and show buttons for both swipe actions and More; tap one to run it, or tap the row to close them. With buttons on, the swipe action runs only when you drag the row clearly past the buttons, so releasing while they show always leaves them open.

Show actions opens a sheet naming the conversation, with Pin to top or Unpin; while enhancement is on, Notification mode, which shows the current mode and opens the three modes to choose from, and Mute or Unmute, where muting can last until you turn it off or for 1, 8, or 24 hours; Turn enhancement on or off; Open in LINE; Dismiss notification; Clear previews; and Delete conversation. Screen readers offer each row's long-press action, both swipe actions, and Delete conversation as actions on the row.

## 1.2.0 (2026-12-06)

### Dialog button press color

Pressing a button in the app’s dialogs, such as OK, Cancel, or the close button, no longer flashes Android’s old orange-yellow highlight. The button now shows a rounded tint of your accent color, matching the rest of the app in light and dark themes.

### LINE call pop-ups

If you turn off pop-ups for LINE, incoming LINE calls can stop popping up too. Turn on Pop up LINE calls when LINE’s pop-ups are off on Home, where a one-line summary has a Learn more link that opens the details in a dialog, and the app shows its own pop-up for an incoming LINE call whenever Android will not pop up LINE’s call notification. The pop-up is silent, because LINE still plays its own ringtone and vibration for the call; a sound here would ring twice. Answer and Decline use LINE’s own buttons, labeled in the app’s language like Ignore, so all three buttons read in one language even when LINE uses another. Ignore removes the app’s pop-up, while the call keeps ringing in LINE; swiping the pop-up away does the same. The pop-up disappears when the call is answered, declined, or missed. The setting is off by default. If you have turned off LINE’s own ringing, add a sound to the LINE incoming calls notification category in Android settings; it then repeats until you act or the call stops ringing. Under On the lock screen, choose Notification (default) or Full-screen call screen. With Full-screen call screen, a locked phone wakes to a call screen with the caller’s name and LINE profile photo, LINE’s Answer and Decline, and Ignore; Answer and Decline that open LINE ask you to unlock first. Android 14 and later need your permission for full-screen notifications, and Home links to that setting until you allow it; until then, calls appear as notifications. While the phone is unlocked, the call still appears as a pop-up.

The buttons are easy to tell apart: the call screen shows them in one row of round buttons with icons and labels, a red Decline on the left, a gray Ignore in the middle, and a green Answer on the right. The app recognizes LINE’s Answer and Decline from the call itself, whatever language LINE uses. With Full-screen call screen chosen, the pop-up uses Android’s call style, with a red Decline, a gray Ignore, and a green Answer; with Notification chosen, Android shows the buttons in its usual color.

The Privacy page now explains which call details the app reads for this pop-up; they are not stored.

Calls are also never handled as messages, even when LINE leaves a call notification without a category, so Replace original notifications and Mute can never dismiss a LINE call.

### Mute chats and still preview them

The Features page has a new card explaining how to keep a chat quiet without losing its previews. Muting a chat in LINE stops LINE from posting its notifications, so there is nothing to preview. Instead, keep the chat’s notifications on in LINE, turn off pop-ups (and sound, if you like) for LINE’s message notifications in Android settings, and set the chat to Mute in this app: LINE’s notification is removed as it arrives, and the messages stay readable in Conversations.

## 1.1.0 (2026-12-05)

### Conversation list layout

The closer conversation list is calmer and gives names more room. The first line shows the name, a smaller notification mode icon in the secondary text color, and the latest time. The message count moves to the right of the message preview as a rounded badge, a circle for single digits, and is the only highlighted element in each row. Icons, counts, and times stay aligned across rows. Choose where the icon appears in Conversation settings → Notification mode icon position: right after the name (default), where a long name is shortened so the icon stays visible, before the name, before the name with the preview indented, next to the time, in an aligned column before the time, or in an aligned column with the time right after it. A live preview above the options shows fictional conversations in the chosen layout with your current icon style, including one with a long name so you can see how it is shortened, and updates as you choose. Demo mode also adds this long-name conversation to Conversations.

### Conversation preview actions

In a conversation preview, Open chat in LINE keeps the app's usual button style but now centers its icon and label and drops the extra arrow after the label. Delete conversation moves beside it as a round red trash button, so the main action stands out and the less common one takes less space. Delete conversation still asks for confirmation, and its name appears when you touch and hold the button.

### Conversation settings

Conversation settings is reorganized. Floating scroll buttons has its own card. The Message storage card now lists Message limit, Message preview storage, and Preview auto-clear as rows with their current values; select a row to open that setting in Settings. Reset per-chat controls and Clear all previews move to a new Manage data card at the end, which notes that they affect every conversation. Each is a row with a red icon and title and a short line saying what is removed and what stays; both still ask for confirmation. The notification mode icon style and position cards each show one live preview of fictional conversations above their options, which updates when you choose, instead of a separate preview button for every option.

### Interface icons

Several icons are clearer and no longer share one symbol for different things. The Conversations page opens Conversation settings with a sliders icon, and the notification's Configure button uses the same icon, so the gear now always means app or Android settings. The notification's Open in LINE button uses the same open-in-new icon as Open chat in LINE. While searching, a back arrow closes the search and an ✕ inside the field clears the text; the ✕ appears only when there is text. On the Permissions page, Keep app active shows an hourglass and Start using shows a forward arrow. The sort icons were redrawn with larger letters and clock so they stay readable at small sizes. The Box arrows style now shows an arrow rising out of an open box for pop-ups and dropping into it otherwise, so it no longer matches the Open chat in LINE icon.

### Interface text

Traditional Chinese text now consistently calls conversations 聊天室, including the conversation search field and the scroll button setting, and uses consistent terms for notification categories and the app process. Keep app active is now 保持應用程式啟用 in Traditional Chinese, matching the rest of the interface. The import confirmation now says that the 50-conversation and message limits apply to imported previews. The light appearance is now called Light instead of White. The count above the conversation list reads as a phrase, such as 11 conversations. In More, the first group is now called General.

### Notification layout choices

The custom aligned renderers have plain names: Standard text (previously BigTextStyle layout), Message list (previously InboxStyle layout), and Bold sender names (previously RemoteViews layout), and the explanation describes what each one does. The selected layout example is outlined and tinted, and the radio buttons under both examples now line up.

### Notification mode icons

Notification mode icons are easier to tell apart and now also appear next to each option under Notification mode in a conversation preview. Choose their look in Conversation settings → Notification mode icons, which shows the Notification with pop-up and Notification without pop-up icons for each of ten styles: Phone (default), Bell, Bell with badge, Filled bell, Chat bubble, Chat bubble with mark, Banner, Eye, Box arrows, and Tray. A live preview above the options shows fictional conversations, including one with a long name, with the chosen style in your current icon position. Mute always shows a crossed-out bell outline. Backups that include app settings now save and restore the chosen icon style and position; older backups keep the current ones.

### Page headers and navigation

Pages share two header styles. Home, Conversations, and More show a large title, and Home now shows the app name; the small brand line at the top of pages is removed. Conversation preview and Permissions now use the same header as other detail pages: a back arrow and title in one row with a short introduction below. On Home, Replace original notifications has a short explanation, and the Features card shows a forward arrow and opens the feature details wherever you tap it. More no longer lists Features, which Home already links to. About, Privacy, and Report or suggest list the official website, privacy policy, contact form, and e-mail as rows that show where they lead instead of long links, and Privacy lists its details as bullet points.

### Permissions page

The Permissions page no longer includes a Language card; change the language in Settings. Each check shows a labeled status, Allowed, Action required, or Manual review, instead of a check mark, an exclamation mark, or an information symbol.

### Scroll buttons

The floating Top and Bottom buttons on Conversations and conversation previews appear only when they lead somewhere: up when you are away from the top and down when you are away from the bottom. They hide while the list scrolls and return shortly after it stops, so they no longer cover the row you are reading.

### Settings page

Settings is shorter. Language, Duplicate message filter, Message limit, Message preview storage, Preview auto-clear, and Notification auto-clear are each one row that shows the current value; select a row to choose in a dialog that includes the explanation. Number settings check the range when you select OK and say which values are allowed. The rows are grouped into General and Message storage, and the Unlimited warning stays on the page while the message limit is Unlimited. In the Notifications card, the explanation is shorter and Notification sound & lock screen is a row that says it opens Android notification settings. Rows that leave the app, here and on About, Privacy, and Report or suggest, end with an open-outside icon instead of a forward arrow.

### Sticker images

Enhanced notifications can now show the sticker itself instead of only “sent a sticker.” Turn on Settings → Sticker images → Show sticker images, then read how the download works and choose Turn on; it is off by default. When it is on, the app downloads each sticker’s public image over HTTPS from LINE’s sticker server, using the address LINE includes in its sticker notification. The notification first shows the text and then updates quietly when the image is ready. Images appear in the Native conversation layout and in the Custom aligned layout’s Bold sender names style; other styles keep showing text.

This is the only time the app uses the network, so the app now includes the internet permission. Downloading shares your device’s IP address and the sticker’s image address with LINE; message text, names, conversations, and settings are never sent. Downloaded images stay in a private cache of up to 200 images and are deleted when you turn the setting off or clear all previews. Saved message previews keep the sticker’s address so the image can return after a restart. The Privacy page, the home page summary, and About describe this network use.

### Theme and app icon choices

On the Theme page, each accent color shows a color sample. On the App icon page, the White sample has a thin outline, and with White selected the layout previews sit on a light gray backing, so the icons stay visible on the white card.

### Update history

Update history is easier to scan. Only the newest release starts open; tap any version to show or hide its changes, and the page remembers what you opened when the screen rotates. The closed-testing builds released before 1.0.0 are gathered under one Closed testing heading, which opens to list each of those versions. Every change is still shown in full when its version is open. Screen readers announce each version as expanded or collapsed and can open or close it directly.

## 1.0.0 (2026-11-28)

### App icon applies immediately

More → App icon no longer has a Save button. Choosing a layout or color applies it to the launcher and notification icons right away, and leaving the page needs no confirmation. Importing a backup that includes app settings now applies its icon choice immediately.

### App name

The app is now named Notification Enhancer for LINE in English and 通知強化 for LINE in Traditional Chinese, so the name no longer starts with LINE's trademark. Google Play found that the previous name could suggest an unauthorized use of a third party's trademark under its Impersonation policy. The app is not affiliated with LINE. The new name appears on the launcher, in Android notification settings, and throughout the app, including Privacy and About. The official website, privacy policy, and contact form links in the app now use https://holey.cc/Tools/NotificationEnhancerForLINE. The Home page header now reads NOTIFICATION ENHANCER / LINE in English and 通知強化 / LINE in Traditional Chinese. In Traditional Chinese, the name appears in bold in descriptions such as Features, Privacy, About, and the permission dialogs.

### Battery optimization request

Open settings on the Battery optimization permission card now explains why the app needs to run in the background, in the same style as the Notification access dialog. Choose Allow, and Android asks directly whether to let the app always run in the background, so you can exempt it without leaving the app. If the device does not offer this request, the existing step-by-step instructions for App info → Battery still appear.

### Contact form link

Added a Contact form link to Report or suggest. Tap it to open the official contact page at https://holey.cc/Tools/NotificationEnhancerForLINE/Contact in your browser, or keep using e-mail.

### Conversation status icons

The closer conversation list now shows the notification status icon, message count, and latest time in that order. The count and time use fixed-width columns, so status icons, counts, and times stay aligned across rows regardless of message count or time width.

### Date and time format

Added a Date and time format setting to Conversation settings, opened with the settings icon on the Conversations page. Smart, the new default, shows only the time for today's messages, Yesterday with the time for the previous day, and the date with the time for older messages. Time only, Date and time, and ISO style (2026-06-15 09:33) are also available. The 12- or 24-hour clock now follows the device setting. App-setting backups preserve this choice.

### Message limit

Added a Message limit setting under Settings that controls how many messages each conversation keeps, from 1 to 500, or Unlimited. The default stays at 100. The limit applies to all conversations; when it is lowered, older messages beyond the new limit are removed right away. Turning on Unlimited shows a warning, because keeping every message until auto-clear removes it can use a lot of memory and storage. App-setting backups preserve this choice.

### Message storage shortcut

Conversation settings now includes a Message storage card with a button that opens Settings at Message limit, next to Message preview storage and Preview auto-clear.

### New icon layouts

More → App icon offers three new layouts: Notification stack, Bell inbox, and Organizer. Each comes in all eight color bases, with a matching notification small icon, and can be saved, backed up, and restored like the existing layouts. The default icon is unchanged.

### Notifications card

In Settings, the Notification buttons card is now named Notifications and also contains the Notification sound & lock screen button, which previously sat alone at the bottom of the page.

### Refreshed icons

Refreshed the Permissions, Theme, Notification layout, App icon, Backup, Privacy, Update history, and About icons under More with solid designs. Each item now has its own icon: Permissions shows a key, Theme shows a palette, Notification layout shows a stacked notification card, App icon shows a launcher tile, Backup shows an archive box, Privacy shows a shield with a padlock, Update history shows a document, and About shows a filled information icon. In Settings, the Notification sound & lock screen button now shows a phone with a bell and sound waves. In Conversation settings, Reset per-chat controls shows a reset arrow and Clear all previews shows a trash can with sweep lines. The view type button on Conversations now shows the current view: stacked rows for Compact and cards with text lines for Detailed. On the Backup page, Export backup shows an upload arrow and Import backup shows a download arrow. Features under More now shows sparkles. On the Permissions page, Notification access shows a bell with a check mark, Background execution shows sync arrows, and Start using shows a solid play button. The listener status on Home now uses tinted icons instead of text symbols: a check mark while listening, a pause symbol when paused, and a warning sign when notification access is needed. That warning now reads Notification access needed instead of Listener paused, so it is distinct from the paused state.

### Scroll button appearance

Fixed clipped shadows around the floating Go to top and Go to bottom buttons on Conversations and conversation previews. Disabled buttons no longer cast shadows, and enabled buttons now show circular touch feedback.

### Search back navigation

Pressing Back while a conversation or message search is open now closes the search and clears the filter instead of leaving the page.

### Updated help text

Features, Privacy, and the notification access prompt now describe the adjustable message limit instead of a fixed 100 messages, and explain that only memory-only previews disappear when the app process stops. Privacy now lists the message limit, date and time format, and conversation list choices among saved settings. The battery setup steps now point to Permissions → Battery optimization.

## alpha 1.16 (2026-11-23)

### Duplicate message filter

Added a configurable duplicate-message time window under Settings. Adjacent messages from the same sender with identical text are now treated as one message when their LINE timestamps differ by no more than the selected value. Choose any whole-millisecond value from 1 to 1000 ms; the default is 50 ms. App-setting backups preserve this choice.

## alpha 1.15 (2026-11-17)

### Simpler confirmation dialogs

Dialogs that already offer a Cancel button, such as Notification access, battery optimization, Reset per-chat controls, and Clear all previews, no longer show a separate Close button in the top-right corner. Use Cancel to close them. The Screenshot taken hint, which has no Cancel button, keeps its Close button.

## alpha 1.14 (2026-11-17)

### Aligned dialog steps

When a numbered or bulleted step in a dialog wraps onto more lines, the extra lines now line up with the step text instead of starting under the number. This makes multi-step instructions such as Battery settings easier to read.

### Consistent confirmation dialogs

Notification access, battery optimization, Reset per-chat controls, and Clear all previews now use the same theme-aware layout as the Screenshot taken hint: a centered icon and heading, a top-right Close button, a readable left-aligned explanation, and actions together on one row. Reset and Clear use warning colors. Long dialog content can be scrolled on smaller screens. Existing actions and confirmation wording are preserved.

## alpha 1.13 (2026-11-17)

### Screenshot hint

On Android 14 and later, taking a screenshot of an app page now shows a polished, theme-aware hint with a privacy icon, a top-right Close icon, centered heading, readable left-aligned explanation, and the remaining actions kept together on one row. When screenshots are allowed, the hint explains that they can include private message previews; when screenshots are blocked, it explains why the captured image may be blank. Select Open Settings to go straight to the Screen privacy section, where you can change Allow screenshots. Some devices do not report screenshots of blocked pages, so the blocked hint may not appear on them. Select Don’t show again to stop the hint, or turn it back on with the Show a hint after screenshots switch in the same section. The app uses Android’s screenshot detection only to show this hint; it cannot see or access the screenshot.

### Screenshot permission setting

Added an Allow screenshots switch to a new Screen privacy section in Settings. It is turned on by default, so existing behavior is unchanged. When turned off, Android blocks screenshots and screen recordings of every app page and hides the app in recent-app previews. The change applies immediately and is remembered after restarting the app.

## alpha 1.12 (2026-11-13)

### Conversation page settings

Moved Reset per-chat controls and Clear all previews to a separate Conversation settings page, opened with the settings icon on the right of the Conversations title. The icon remains available in the compact title while scrolling. Added a Show Top and Bottom buttons switch that controls floating scroll buttons on both Conversations and conversation previews. The switch is enabled by default, applies immediately, and remembers your choice after restarting the app. Buttons remain hidden when all content fits on screen.

### Conversation preview compact title

When a conversation preview heading collapses while scrolling, the compact title now shows Conversation preview followed by the sender or group name in parentheses, for example Conversation preview (Alex Chen). Returning to the top restores the full Conversation preview heading. Long titles are shortened with an ellipsis to keep the compact title on one line.

## alpha 1.11 (2026-11-13)

### Collapsing page headings

The page heading on Conversations, conversation previews, and More now becomes compact while scrolling: the full-size title and subtitle scroll away, then a smaller title remains visible. Returning to the top restores the full heading. The compact title overlays the scrolling content without resizing it, preventing the heading from fluttering or pushing the page back toward the top.

### Conversation page navigation

Removed the redundant Back to Home icon from the top-level Conversations page. Use the persistent bottom navigation to move between Home, Conversations, and More; conversation previews retain their Back to all conversations icon.

### Conversation scroll shortcuts

Added floating Go to top and Go to bottom buttons to Conversations, matching conversation previews. On both pages, the button pair stays hidden when all content fits within one page; otherwise each button indicates whether scrolling in its direction is currently available.

### Demo conversation deletion

Deleting a conversation now removes it from the isolated fictional demo session instead of immediately regenerating it from the deterministic fixtures. Starting a new demo scenario restores the original fixtures, while production deletion continues to remove captured history, saved settings, notifications, and shortcuts from local app storage.

## alpha 1.10 (2026-11-13)

### Conversation and message search

Added a Search icon immediately before Sort by on Conversations and conversation previews. Tap it to replace the full control row with a text field, then filter conversation names or message text as you type without leaving the page or forcing its scroll position to move. The expanded toolbar includes a Backspace button inside the textbox to clear the text while continuing to search and a separate X button outside the textbox to close Search. Conversation previews use icons without a Sort by text label. Search ignores letter case, keeps the selected sort order, and shows when no results match. Closing search clears the filter and restores the toolbar controls.

## alpha 1.9 (2026-11-12)

### Conversation preview sorting

Added Sort by above the messages in a conversation preview, with only Newest first and Oldest first. Oldest first preserves the existing default. The selection is remembered separately from conversation-list sorting and remains applied when messages arrive or expire.

## alpha 1.8 (2026-11-12)

### Conversation control spacing

Reduced the space between the Sort by and View type icons on the Conversations page while retaining their order and full height.

### Sort indicators

The Sort by button now shows a clock for time ordering or Aa for name ordering, together with an up or down arrow that indicates the selected direction.

## alpha 1.7 (2026-11-11)

### Optional local preview storage

Added a Message preview storage setting. Memory only remains the privacy-preserving default and loses previews when the app process stops. Local device storage keeps the bounded previews in the app’s private on-device storage across app updates, app restarts, and device restarts; uninstalling or clearing previews deletes them. App-setting backups preserve the choice.

## alpha 1.6 (2026-11-10)

### Conversation list controls

Moved Sort by and View type into icon buttons on the right side of the conversation-count row. Each button opens its selection dialog and includes the current choice in its accessibility description and tooltip.

### Conversation sorting

Added Sort by on Conversations with Newest first (default), Oldest first, Name (A–Z), and Name (Z–A). The selected order is remembered and reapplied when previews update.

### Conversation view modes

Added Detailed and Compact view choices on Conversations, with Compact as the default and the selection remembered. Compact view puts the conversation name, notification-mode icon, message count, and latest time on one row above the message preview, with tighter spacing. Detailed view shows the notification mode as text below the name. Icons distinguish pop-up, no pop-up, muted, and enhancement-off states and include accessible descriptions.

### Language switching reliability

Changing the app language no longer restores stale language-button states during page recreation. The fictional-message preview also follows language selections without changing saved app settings, preventing repeated Settings restarts when switching to Traditional Chinese.

## alpha 1.5 (2026-11-09)

### App icon 1 badge repair

Closed the gap at the lower-left edge of the circle around the plus in app icon 1 for all eight colors and its matching notification icons.

### App icon badge variants

Added three icon layouts alongside the existing choices: Three dots sparkle and LINE text sparkle replace the plus circle with the Message sparkle star; Message plus replaces that star with the plus circle. All three support the eight icon colors, matching notification icons, and app-setting backups.

### App icon order

Numbered the six app icons and picker choices in this order: 1 Three dots, 2 LINE text, 3 Message plus, 4 Three dots sparkle, 5 LINE text sparkle, and 6 Message sparkle. Matching notification icons follow the same numbers. Existing saved choices, launcher entries, and backups retain their designs; retired artwork is kept separately.

### Listener access alert

Home now shows a red Listener paused alert with a notification-access explanation when Process LINE notifications is enabled but notification access is disabled. Turning processing off keeps the neutral paused state. The alert supports light and dark themes, English, and Traditional Chinese.

## alpha 1.4 (2026-11-03)

### App icon saving

Tapping Save on the App icon page no longer closes the app unexpectedly. The selected layout and color now replace the launcher icon and update the notification icon immediately. Previously the choice was remembered but never applied, so both icons kept their old appearance.

### Backup recreation reliability

Backup exports and imports now continue when Android recreates the Backup page. The current page keeps its controls disabled while work continues and receives the export result or import confirmation when the operation finishes.

### Conversation identity privacy text

The Privacy page now explains that LINE can change or reuse source identifiers, which can create a separate conversation entry or prevent the app from distinguishing conversations.

## alpha 1.3 (2026-11-02)

### Android notification reliability

Restored structured-notification processing on Android 8–10 without calling an Android 11 API. Periodic cleanup now preserves unexpired enhanced notifications retained by Android after the app process restarts.

### Chat control reset

Resetting all per-conversation controls now immediately refreshes visible enhanced notifications so their alert behavior matches the restored default pop-up mode.

### Configurable auto-clear

Removed the fixed 24-hour expiry. Preview memory and enhanced notifications now have separate auto-clear settings that each default to Never and offer 1, 3, 7, and 30-day choices. App-setting backups preserve both choices, and the in-app limitation, privacy, access, and import text describes the configurable behavior.

### Conversation identity isolation

Conversations now use LINE shortcut identifiers or Android source-notification keys instead of visible titles. Same-titled contacts, groups, and OpenChats keep separate previews, settings, notifications, and LINE links; an existing name-based configuration migrates once to the first matching source identity.

### Direct-chat notification titles

Direct-chat notifications no longer repeat the conversation title as both the notification heading and sender name on newer Android versions.

### Feature limits reminder

Added a limitations link to the Message stacking description on the in-app Features page. The link opens the preview retention, conversation, message, expanded-line, and device-dependent notification limits.

### Launcher icon upgrade cleanup

Applying a current launcher icon now disables any retired layout 4 or 5 launcher alias that remained enabled across an app upgrade, preventing duplicate launcher entries.

### Private Android data transfer

Added explicit Android 12 and later extraction rules that exclude all app data from cloud backup and device-to-device transfer, including private conversation names and settings.

### Report icon

Changed Report or suggest to use an email icon so it is visually distinct from Conversations.

### Runtime language resources

Disabled App Bundle language splitting so English and Traditional Chinese resources are always installed and remain available to the in-app language switch.

### Top-level More page

Moved More into MainActivity as a top-level page that matches Home and Conversations. Switching bottom-navigation pages no longer launches a separate activity or shows its transition animation.

## alpha 1.2 (2026-11-01)

### History maintained in Markdown

The update-history timeline now reads the bundled README.en-US.md or README.zh-TW.md file for the selected language. Edit the corresponding language file and rebuild the app to update the timeline.

### Official website and privacy links

Added official website and privacy links inside the app: https://holey.cc/Tools/LineNotificationEnhancer https://holey.cc/Tools/LineNotificationEnhancer/Privacy

### Optimized layouts

Improved app layouts for a clearer, more consistent presentation.

## alpha 1.1 (2026-10-31)

### About and official links

Reordered About to show the app purpose, on-device processing, official website, and version. The independent-project notice now appears under the app description. Updated the official website and privacy links to use holey.cc/Tools/LineNotificationEnhancer. Update history now groups changes along a timeline grouped by version and release date, newest first.

### Cleaner More pages

Cleaned up the More pages and grouped notification preferences, appearance, data, and app information for easier navigation.

### Selective backups on one page

More opens a dedicated Backup page for export and import. Select app settings, conversation settings, or both, and optionally include message previews. Unselected data stays unchanged. New backups identify their sections; older backups remain readable.

### Updated app icons

Updated the app icons, removed extra options, and added different visual styles.

## alpha 1.0 (2026-10-31)

### Conversations

A dedicated Conversations page includes reset, clear, export, and import actions. Backups include messages and settings; imports merge data without reposting notifications. Configured conversations remain visible without history. Delete conversation clears its captured history, saved configuration, enhanced notification, and shortcut.

### Navigation and information

Home contains listener status and notification switches. Paused status is gray. The sidebar provides Home, Conversations, Privacy, Update history, and About. Settings and conversation navigation use icon buttons. The project and app name are LINE Notification Enhancer.

### Notifications

Settings offers native conversation notifications with sender avatars or a custom-aligned text history without the sender-avatar column. Both layouts retain the conversation image and shortcut. Each conversation supports pop-ups, no pop-ups, or mute. New messages append to the active notification rather than rebuilding from app history. After dismissal, a new notification starts with the new message.

### Permissions

A permission checklist shows live status, setup actions, language selection, and manually reviewed battery settings. Swipe right to open the sidebar on any page; swipe left in the sidebar or tap outside it to close. Vertical scrolling does not open the sidebar.

### Setup and languages

Setup includes notification access, notification permission, and instructions for Unrestricted battery mode. Setup button text is left-aligned. LINE notification settings are accessible when replacement is enabled. The interface supports English (US), Traditional Chinese (Taiwan), and following the system language.
