# Last Plate User Guide

**Version 1.0 · December 2026 · Applies to the Last Plate MVP**

Last Plate is a food rescue platform. It connects organisations that have surplus, edible food (restaurants, supermarkets, bakeries, caterers, farms and distributors) with soup kitchens and community feeding organisations that can put it to use.

This guide explains how to use the website. It is written for three kinds of user:

| You are… | Your organisation's role | Start at |
|---|---|---|
| Someone with surplus food to give | **Service Provider** | [Part 3: Providers](#3-for-providers-giving-food) |
| Someone who feeds people and wants food | **Service Consumer** | [Part 4: Consumers](#4-for-consumers-receiving-food) |
| A platform administrator | Administrator | [Part 6: Administrators](#6-for-administrators) |

Everyone should read [Part 1](#1-getting-started) and [Part 2](#2-your-organisation-and-approval).

---

## Contents

1. [Getting started](#1-getting-started)
2. [Your organisation and approval](#2-your-organisation-and-approval)
3. [For providers: giving food](#3-for-providers-giving-food)
4. [For consumers: receiving food](#4-for-consumers-receiving-food)
5. [Handovers: completing a donation](#5-handovers-completing-a-donation)
6. [For administrators](#6-for-administrators)
7. [Reporting a problem](#7-reporting-a-problem)
8. [The Impact page](#8-the-impact-page)
9. [Privacy and safety](#9-privacy-and-safety)
10. [Troubleshooting and questions](#10-troubleshooting-and-questions)
11. [What this version does not do](#11-what-this-version-does-not-do)
12. [Glossary](#12-glossary)

---

## 1. Getting started

### 1.1 How a donation works

1. An organisation registers and sends its details. A platform administrator **approves** it. Until then it cannot give or request food.
2. An approved **provider** lists surplus food.
3. An approved **consumer** finds nearby food and requests a quantity.
4. The provider **approves** the request. The approved quantity is **reserved**, so the same food cannot be promised twice.
5. The exact collection address is shown **only to the approved consumer**, after approval.
6. When the food changes hands, **both organisations confirm the quantity**. The donation is then recorded.

Last Plate does not take payments. If a delivery fee applies, it is agreed on the platform and **paid directly between the two organisations**.

### 1.2 Signing in and creating an account

Last Plate uses Amazon Cognito for sign-in.

1. Open the Last Plate website. Choose **Sign in or create an account** (or **Sign In** in the top bar).
2. On the sign-in page choose **Sign in to Last Plate**. You are taken to the secure sign-in page.
3. **New users:** choose the option to create an account, enter your email address and a password, and enter the verification code sent to your email.
4. After signing in you land on **My Organisation**.

Your personal account is separate from your organisation. You act on behalf of one organisation.

### 1.3 Signing out

Choose **Sign Out** in the top bar. Sign out when you use a shared computer.

### 1.4 The top navigation bar

When you are signed in, the bar shows:

| Link | What it is for |
|---|---|
| **My Organisation** | Your organisation, its status, and verification |
| **My Listings** | Food you have listed (providers) |
| **My Requests** | Requests you have made (consumers) |
| **Handovers** | Collections to confirm |
| **Impact** | How much food has been handed over |
| **Reports** | Problems you have reported |
| **Trust & Safety** | Administrators only |
| **Browse Food** | Find available food (consumers) |
| **Admin** | Administrators only |

You can see every link, but you can only use the ones that match your organisation's role. If you try something your role does not allow, you will see a message such as *"Only Service Consumer organisations can request donations"*. The current page is highlighted in the bar.

---

## 2. Your organisation and approval

### 2.1 One user, one organisation

- Each person belongs to **one** organisation.
- An organisation has **exactly one role**, chosen when you register: **Service Provider** (donates food) or **Service Consumer** (receives food). **The role cannot be changed later.**
- An organisation cannot do both. A supermarket that also wants to receive food would need a separate organisation and a separate user account.

> In this version there is no way to invite colleagues. Each organisation has the one user who registered it.

### 2.2 Registering your organisation

Open **My Organisation**. If you have none, choose **Register an Organisation** (or go to the registration page). Fill in:

| Field | Notes |
|---|---|
| **Organisation Name \*** | Maximum 255 characters |
| **Platform Role \*** | *Service Provider (donate food)* or *Service Consumer (receive food)*. This is permanent |
| **Description** | What the organisation does (up to 2000 characters) |
| **Contact Email \*** | Must be a valid email address. This is the address Last Plate would use to contact the organisation |
| **Contact Phone** | Optional |
| **Street Address** | Optional |
| **City \*** | |
| **Country \*** | Defaults to South Africa |

Choose **Register Organisation**. You are returned to **My Organisation**, where the status is **Pending Verification**.

### 2.3 Submitting verification information

Administrators need to know who you are before approving you. On **My Organisation**, choose **Submit Verification Information** and fill in:

| Field | Notes |
|---|---|
| **Organisation Type / Category** | For example *Restaurant*, *Supermarket*, *NPO* |
| **Registration Number** | If applicable |
| **Primary Contact Name \*** | |
| **Description of Activities \*** | What you do and how you plan to use Last Plate (up to 5000 characters) |

Choose **Submit Verification**. The status becomes **Under Review**.

### 2.4 What each status means

| Status | What it means | What to do |
|---|---|---|
| **Pending Verification** | You registered, but have not submitted verification yet | Submit your verification information |
| **Under Review** | An administrator is reviewing it | Wait |
| **More Information Required** | The administrator needs more detail | Update and submit your verification again |
| **Approved** | You can use all features for your role | Start giving or requesting food |
| **Rejected** | The registration was not approved | Contact the platform administrators |
| **Suspended** | Your organisation's access was stopped | Contact the platform administrators |

Until you are **Approved**, you cannot publish listings or request food.

---

## 3. For providers: giving food

You need an **approved Service Provider** organisation.

### 3.1 The life of a listing

| Status | Meaning |
|---|---|
| **Draft** | Saved but not visible to anyone else |
| **Available** | Published. Consumers can find and request it |
| **Fully Reserved** | All of the quantity has been approved for requests |
| **Withdrawn** | You took it off the platform |
| **Expired** | Its collection deadline has passed |

### 3.2 Creating a listing

Go to **My Listings** and choose **+ New Listing** (or **Create your first listing**).

| Field | Notes |
|---|---|
| **Title \*** | For example *Surplus Bread Loaves* |
| **Food Category \*** | Prepared Meals, Fresh Produce, Bakery, Dairy, Meat & Fish, Dry Goods, Beverages or Other |
| **Quantity Available \*** | A whole number of at least 1 |
| **Unit \*** | Free text, for example *kg*, *loaves*, *portions* |
| **Description** | Optional |
| **Use-By Date** | Optional |
| **Collection Deadline \*** | The last moment food can be collected. Must be in the future |
| **Storage Requirements** | For example *Keep refrigerated* |
| **Allergens** | For example *Gluten, Dairy* |
| **City \*** | The public location shown to consumers |
| **Exact Collection Address** | Private. Shared only after you approve a request |
| **Delivery Arrangement** | *Collection by recipient* (default), *Free delivery by provider*, or *Paid delivery* |
| **Delivery Fee (R) \*** | Only for *Paid delivery* |

Choose **Save as Draft**. The listing appears in **My Listings**.

### 3.3 Confirming the collection location

A listing can only be **published** once its location is confirmed. This is how nearby consumers find it.

1. In **Exact Collection Address**, type the address.
2. Choose **Find address** (or press Enter).
3. Up to five matches appear. Choose **Use this location** on the right one.
4. You will see **Location confirmed: …**.

Notes:

- If a match shows *"Low confidence match. Check that this is the right address before using it."*, check it carefully before using it.
- If you see *"No matching address found"*, check the spelling or try a shorter address.
- If you see *"Address search is temporarily unavailable"*, you can still save the draft, but you cannot publish until address search works again (see [Troubleshooting](#10-troubleshooting-and-questions)).
- Address search covers **South Africa only**.
- The exact address and its coordinates are **never shown to the public**. Consumers see only the city and a rounded distance.

### 3.4 Publishing, editing and withdrawing

In **My Listings** each card shows its status, available and reserved quantity, deadline and delivery arrangement. A listing without a confirmed location shows an orange **Location not confirmed** badge.

| Button | When | What it does |
|---|---|---|
| **Publish** | Draft | Makes it visible to consumers. Disabled until the location is confirmed |
| **Edit** (or **Confirm location**) | Draft or Available | Opens the edit form |
| **Withdraw** | Available | Removes it from search |
| **Requests** | Any | Opens the requests received for it |
| **View** | Any | Opens the listing page |

**Editing:** for privacy, the exact address is **not shown after saving**. When you edit, enter it again and use **Find address** to confirm it. If you change the address and do not confirm it, the saved location is removed. You cannot reduce the quantity below what is already reserved.

**Withdrawing:** you cannot withdraw a listing that has reserved quantity. Ask the consumer to cancel the approved request first.

### 3.5 Handling requests

Choose **Requests** on a listing to see everything requested. Each request shows the quantity, the arrangement, the consumer's notes and its status.

For a **Pending** request:

- **Approve:** the **full requested quantity is reserved** for that consumer. The consumer is then shown the exact address. A handover is created automatically (see [Part 5](#5-handovers-completing-a-donation)). If the listing becomes fully reserved, its status changes to **Fully Reserved**.
- **Reject:** choose **Reject**, optionally type a reason, then **Confirm Reject**. The consumer can see the reason.

You can only approve what is left. If the remaining quantity is smaller than the request, the approval is refused. The quantity cannot be partly approved in this version.

If a consumer cancels an **approved** request, the reserved quantity is released and the listing becomes **Available** again.

---

## 4. For consumers: receiving food

You need an **approved Service Consumer** organisation.

### 4.1 Finding food

Go to **Browse Food** ("Available Food Donations").

**Search near a place** (recommended, so you can sort by distance):

- **Use my location** uses your browser's location. Your browser will ask for permission. If it fails you will see *"We could not get your location. Allow location access in your browser, or type an address instead."*
- Or type an address under **Or search near an address**, choose **Find address**, then **Use this location**.
- Once a location is set, the **Radius** drop-down appears: 5, 10, 25 (default), 50 or 100 km. Choose **Clear location** to remove it.

**Filters:**

- **Category** buttons: All and the eight food categories.
- **Delivery:** Any, Collection by recipient, Free delivery by provider, Paid delivery.
- **Collect before:** only food that can be collected by that date and time.

Each result shows the title, the quantity left, the category, city, the delivery arrangement (with any fee), the collection deadline and the distance. Distance is rounded to whole kilometres, so you may see *"Under 1 km away"*. Choose **View Details** to open the listing. Use **Previous** and **Next** if there are many pages.

Only food that is **Available**, **not past its deadline**, and **has quantity left** appears. Without a location you still see the list, but with no distances.

> Location is held in your browser for searching only. Last Plate does not store your search location.

### 4.2 Requesting food

On a listing page, in **Request This Donation**:

| Field | Notes |
|---|---|
| **Quantity \*** | At least 1, and no more than what remains |
| **Notes (optional)** | Special requirements for the provider |

If the listing has **Paid delivery**, a yellow box shows the fee. By submitting, you acknowledge it. Payment is arranged directly with the provider, outside the platform.

Choose **Submit Request**. You will see *"Request submitted!"* and a link to **My Requests**.

Rules:

- You can have **one active request** (Pending or Approved) per listing.
- You cannot request more than the quantity remaining.
- If the listing is fully reserved, the form does not appear.

### 4.3 Following your requests

**My Requests** lists everything you have asked for:

| Status | Meaning |
|---|---|
| **Pending** | Waiting for the provider's decision |
| **Approved** | Your quantity is reserved. The **Collection Address** appears on the request |
| **Rejected** | Declined. Any reason the provider gave is shown |
| **Cancelled** | You cancelled it |
| **Completed** | The handover was confirmed by both sides |

You can **Cancel Request** while it is Pending or Approved. Cancelling happens straight away, with no confirmation prompt. If it was approved, the reserved quantity is released for others.

---

## 5. Handovers: completing a donation

When a provider approves a request, a **handover** is created automatically. Both organisations see it under **Handovers**. The page shows a short code for the handover, the arrangement, a status, and the quantities handed over and received.

### 5.1 The steps

| Step | Status shown | Who acts |
|---|---|---|
| 1 | **Awaiting delivery fee acceptance** (paid delivery only) | Consumer |
| 2 | **Awaiting provider confirmation** | Provider |
| 3 | **Awaiting consumer confirmation** | Consumer |
| Done | **Completed** or **Completed with quantity discrepancy** | |

1. **Accept the delivery fee (consumer, paid delivery only).** You will see *"The provider proposes a delivery fee of R…. Payment is made directly to the provider, outside Last Plate."* Choose **Accept delivery fee**. The provider cannot confirm until you do.
2. **The provider confirms** after the food leaves: enter **Actual quantity handed over**, add optional notes, choose **Confirm**.
3. **The consumer confirms** after receiving it: enter **Actual quantity received**, add optional notes, choose **Confirm**.

The order is fixed. The consumer can only confirm after the provider has.

### 5.2 Quantity differences

If the quantity the provider handed over and the quantity the consumer received are **not exactly the same**, the handover is marked **Completed with quantity discrepancy** with a note such as *"Provider handed over 10; consumer received 8."* The donation still counts as completed, but administrators can see the difference and review it.

Enter the numbers carefully. A confirmation cannot be undone.

### 5.3 Cancelling

A consumer can cancel an approved request from **My Requests** before it is completed. Once the handover is completed, it cannot be cancelled.

---

## 6. For administrators

Administrators are set up by the platform operators. If you cannot open the Admin pages, your account has not been given administrator access (see [Troubleshooting](#10-troubleshooting-and-questions)).

### 6.1 Reviewing organisations

Open **Admin** ("Organisation Management").

- Filter by **All**, **Pending Review**, **Approved**, **More Info Required**, **Rejected**, **Suspended** or **Pending Verification**.
- The table shows name, role, status and city. Choose **Review** to open an organisation.

On an organisation's page you can read its profile and verification information, and use **Actions**. You can add an optional **Reason / Note**, which is stored with the decision in the audit log.

| Current status | Actions available |
|---|---|
| **Under Review** | **Approve**, **Reject**, **Request More Info** |
| **Approved** | **Suspend** |
| **Suspended** | **Reactivate** (returns it to Approved) |
| Any other | None |

The **Audit Log** at the bottom records every decision, the reason, and the time. Only organisations that are **Under Review** can be approved, rejected, or sent back for more information.

### 6.2 Trust & Safety

Open **Trust & Safety** ("Trust and Safety"). It has three tabs.

**Reports.** Filter by **Open** (the default), **Under review**, **Resolved**, **Dismissed** or **All**. Each report shows its subject, what it is about, and the description. For an open report you can add a **Note for the reporter** and then:

- **Start review** (open reports only)
- **Resolve**
- **Dismiss**

The note you write is shown to the reporter as an *Administrator note*. Closed reports cannot be changed again.

**Discrepancies.** Handovers where the handed-over and received quantities differ. It shows the note, and both numbers.

**Audit log.** A table of recorded administrator events (when, action, target). It includes report submissions and report decisions.

---

## 7. Reporting a problem

Any signed-in user with an organisation can report a problem, such as a safety concern, a dispute, or an issue with a donation.

1. Open **Reports**, then **Report a problem**.
2. Choose **What is this about?**: *A food listing*, *A donation request*, *A handover*, *An organisation* or *Something else*.
3. If it is not "Something else", paste the **reference (id)** of the item. The id is shown in the page address or details.
4. Enter a **Subject** and a **Description**. Both are required.
5. Choose **Submit report**.

**Reports** (the page) lists your reports and their status: **Open**, **Under review**, **Resolved** or **Dismissed**. An administrator's note appears on the report when it is decided.

Reports go to the platform administrators. For an emergency involving health or safety, contact the relevant authorities first.

---

## 8. The Impact page

**Impact** shows what Last Plate has achieved, across the whole platform:

- **Completed handovers**
- **Approved requests**
- **Food listings created** and **Donation requests**
- **Approved providers** and **Approved recipients**
- **Food confirmed as received**, in the unit recorded by the provider (for example kg or loaves). Units are **not added together**, because they are not comparable.

If some completed handovers had differing quantities, a note says so. The page does not estimate meals.

---

## 9. Privacy and safety

- **Exact addresses stay private.** A listing's exact address is shown only to the consumer whose request was **approved**, on that request. It is never in search results or on public pages, and it is never included in emails.
- **Approximate information only in search.** Search results show the city and a distance rounded to whole kilometres.
- **No payments.** Last Plate never handles money. Any delivery fee is paid directly between organisations.
- **Approved organisations only.** Giving and requesting food are limited to approved organisations, and administrators can suspend an organisation.
- **Permissions are checked on the server.** Hiding or showing a button is never the only protection.
- **Food safety is the provider's responsibility.** Describe the food honestly, including the use-by date, storage needs and allergens. Last Plate does not inspect or certify food.
- **Address search credit.** Address search uses Amazon Location Service. The notice at the bottom of each page links to its data sources and attribution.

---

## 10. Troubleshooting and questions

| What you see | What it means and what to do |
|---|---|
| You are sent to the sign-in page | You are signed out, or your session expired. Sign in again |
| *"Session expired. Please sign in again."* | Same as above |
| *"You do not have permission to perform this action."* or a message such as *"Only Service Provider organisations can manage food listings"* | Your organisation's role does not allow it, or it is not approved yet. Check **My Organisation** |
| **Publish** is greyed out | The listing's location is not confirmed. Edit it, use **Find address** and **Use this location** |
| *"Address search is temporarily unavailable"* | Address search is off or temporarily failing. You can still save drafts, but you cannot publish until it works. Ask your administrator to check address search |
| **Browse Food** shows nothing | No food matches. Clear filters, widen the **Radius**, or check back later |
| *"Requested quantity … exceeds available quantity"* | Ask for less. Someone may have just been approved |
| You cannot request again | You already have a Pending or Approved request for that listing. Check **My Requests** |
| You cannot withdraw a listing | Some of it is reserved. Ask the consumer to cancel the approved request first |
| *"Cannot transition to … from …"* (admins) | The organisation is not in the right status for that action. Refresh the page |
| A paid delivery cannot be confirmed by the provider | The consumer has not accepted the delivery fee yet |
| I cannot see the Admin pages | You are not an administrator. Administrator access is granted by the platform operators |
| I want to change my organisation's role | The role is permanent. Register a new organisation with a different account |

**Can I use Last Plate on my phone?** The pages are built to adapt to small screens, but this has not been formally tested on phones. A desktop or laptop is the safest choice for now.

**Can two people from my organisation use it?** Not in this version. Each organisation has the one user who registered it.

**Can I add photos to a listing?** Not in this version.

---

## 11. What this version does not do

Last Plate is a working MVP. These limits are deliberate or not built yet:

- **No email delivery.** The application records notifications (for example "request approved"), but this version does **not send real emails**. Check **My Requests**, **Handovers** and **My Organisation** for updates instead.
- **No photos or document uploads.**
- **No inviting colleagues** or sharing an organisation between several users.
- **No partial approval.** A provider approves the full quantity requested, or rejects it.
- **No in-app messaging, payments, or driver marketplace.** Organisations arrange details and any fee between themselves.
- **No mobile apps.** Use the website.
- **Listings do not close automatically after a handover.** Quantity that has been reserved stays reserved on the listing.
- **Expired listings:** a listing past its deadline stops appearing in search and cannot be requested, but its status label may stay as it was.
- **Address search covers South Africa** only.

---

## 12. Glossary

| Term | Meaning |
|---|---|
| **Service Provider** | An organisation that gives surplus food |
| **Service Consumer** | An organisation that receives food to feed people |
| **Approved** | Reviewed and accepted by a platform administrator |
| **Listing** | A description of surplus food offered by a provider |
| **Request** | A consumer's request for a quantity of a listing |
| **Reserved** | Quantity set aside for an approved request, so it cannot be promised twice |
| **Handover** | The record of food changing hands, confirmed by both sides |
| **Discrepancy** | The provider and consumer entered different quantities |
| **Collection deadline** | The last time food can be collected |
| **Administrator** | A platform user who approves organisations and handles reports |
| **Impact** | The total food confirmed as handed over |

---

*This guide describes the application as built. If something on screen differs from this guide, the screen is correct. Please tell the platform administrators so the guide can be updated.*
