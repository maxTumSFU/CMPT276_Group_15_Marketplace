
# SFU Marketplace

## Project Overview

SFU Marketplace is a website where SFU students and staff can buy and sell new or used items. Users can create an account, post items for sale, browse listings, save favourites, and message sellers.

## Technologies Used

- Java and Spring Boot
- HTML, CSS, and JavaScript
- Thymeleaf
- PostgreSQL
- Cloudinary
- Render
- Pickup Location API

## Iteration 1 – Basic Features

In Iteration 1, we built the main features needed to get the marketplace working.

- Created user registration, login, and logout.
- Added Student and Admin roles.
- Created a form for users to post listings.
- Saved listing information in PostgreSQL.
- Created the main page to display available listings.
- Set up the database and deployed the application to Render.

## Iteration 2 – Additional Features

In Iteration 2, we added more features to make the marketplace easier to use.

- Created an Admin Dashboard to view registered users.
- Added messaging between buyers and sellers.
- Added photo uploads for listings using Cloudinary.
- Allowed users to delete their listings.
- Added the ability to save and remove favourite listings.
- Added ratings and reviews for sellers.
- Added a search feature to find listings.

## Iteration 3 – Final Features and Improvements

In Iteration 3, we focused on completing the remaining features and fixing issues across the website.

- Restricted registration to users with an SFU email address.
- Allowed users to edit their listings.
- Added the option to mark listings as sold or available.
- Integrated a pickup location API into listing details.
- Added a page where users can view a seller's other listings.
- Improved access to personal listings, favourites, and conversations.
- Allowed users to save favourites directly from the main page.
- Displayed sellers' average ratings on listing details.
- Improved the website's design and navigation.
- Fixed issues with listing dates, reviews, and page navigation.
- Added tests for features from all three iterations.
- Updated the project requirements document.

- 
## Future Work

If we had more time to continue working on the project, we would like to make the following improvements:

- **Notifications:** Notify users when they receive a new message or a response to their listing.
- **Report Listings and Users:** Allow users to report inappropriate listings or accounts for admin review.
- **User Profile Page:** Create a profile page where users can manage their account information and view their activity
- **Password Reset:** Allow users to reset their passwords if they forget them.
- **More Automated Tests:** Add more tests for different user roles, error cases, and important user actions.


## Running the Project

1. Clone the GitHub repository.
2. Open the `sfu_marketplace` folder.
3. Set up the required environment variables and PostgreSQL database.
4. Run the application using:

```powershell
.\mvnw.cmd spring-boot:run
```

5. Open the application at `http://localhost:8080`.
