package controller;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import util.ProductStringUtils;
import util.StringUtils;
import model.AboutUsModel;
import model.CartModel;
import model.OrderModel;
import model.PasswordEncryptionWithAes;
import model.ProductsModel;
import model.UsersModel;

public class DatabaseController {

    public Connection getConnection() throws SQLException, ClassNotFoundException {
        // --- FIX 1: Use the correct MySQL 8+ driver class name ---
        // The old "com.mysql.jdbc.Driver" is deprecated and mismatches your error logs.
        Class.forName("com.mysql.cj.jdbc.Driver"); 
        
        // This connection string is correct (you already added useSSL=false)
        String url = "jdbc:mysql://localhost:3306/watch_it?useSSL=false";
        String user = "root";
        String pass = "Reshma@MYSQL_20";
        return DriverManager.getConnection(url, user, pass);
    }

    public int addUser(UsersModel userModel) {
        try (Connection con = getConnection()) {
            PreparedStatement checkUsernameUser = con.prepareStatement(StringUtils.GET_USERNAME);
            checkUsernameUser.setString(1, userModel.getUserName());
            ResultSet checkUsernameRs = checkUsernameUser.executeQuery();

            if (checkUsernameRs.next() && checkUsernameRs.getInt(1) > 0) {
                return -2; // Username exists
            }

            PreparedStatement checkPhoneUser = con.prepareStatement(StringUtils.GET_PHONE);
            checkPhoneUser.setString(1, userModel.getPhone());
            ResultSet checkPhoneRs = checkPhoneUser.executeQuery();

            if (checkPhoneRs.next() && checkPhoneRs.getInt(1) > 0) {
                return -4; // Phone Number exists
            }

            PreparedStatement checkEmailUser = con.prepareStatement(StringUtils.GET_EMAIL);
            checkEmailUser.setString(1, userModel.getEmail());
            ResultSet checkEmailRs = checkEmailUser.executeQuery();

            if (checkEmailRs.next() && checkEmailRs.getInt(1) > 0) {
                return -3; // Email exists
            }

            String encryptedPassword = PasswordEncryptionWithAes.encryptPassword(
                userModel.getPassword(),
                "U3CdwubLD5yQbUOG92ZnHw=="
            );

            PreparedStatement st = con.prepareStatement(StringUtils.SIGNUP);
            st.setString(1, userModel.getUserName());
            st.setString(2, userModel.getEmail());
            st.setString(3, userModel.getLocation());
            st.setString(4, userModel.getPhone());
            st.setString(5, encryptedPassword);
            st.setString(6, userModel.getImageUrlFromPart());
            
            // Set is_Admin: if null or empty, default to "0" (regular user)
            String isAdminValue = userModel.getIsAdmin();
            if (isAdminValue == null || isAdminValue.isEmpty()) {
                isAdminValue = "0";
            }
            st.setString(7, isAdminValue);
            
            System.out.println("SIGNUP: Registering user with is_Admin = " + isAdminValue);
            
            int result = st.executeUpdate();
            return result > 0 ? 1 : 0;
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace();
            return -1;
        } catch (Exception ex) {
            ex.printStackTrace();
            return -1;
        }
    }
    
    // add contactUs (No changes needed)
    public int addContactUs(AboutUsModel aboutUsModel) {
        try (Connection con = getConnection()) {
            
            PreparedStatement st = con.prepareStatement(StringUtils.ABOUTUS);
            st.setString(1, aboutUsModel.getUserEmail());
            st.setString(2, aboutUsModel.getUserPhone());
            st.setString(3, aboutUsModel.getMessage());

            int result = st.executeUpdate();
            return result > 0 ? 1 : 0;
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); // Log the exception for debugging
            return -1;
        } catch (Exception ex) {
            ex.printStackTrace();
            return -1;
        }
    }

    public int getLogin(String email, String password, String isAdmin) {
        try (Connection con = getConnection()) {
            PreparedStatement user = con.prepareStatement(StringUtils.GET_LOGIN_INFO);
            user.setString(1, email);
            ResultSet rs = user.executeQuery();
            
            if (rs.next()) {
                String userDb = rs.getString("email");
                String encryptedPassword = rs.getString("password");
                String adminRoleFromDB = rs.getString("is_Admin"); // Get admin status from database
                
                String decryptedPassword = PasswordEncryptionWithAes.decryptPassword(
                    encryptedPassword, 
                    "U3CdwubLD5yQbUOG92ZnHw=="
                );
                
                System.out.println("=== DATABASE LOGIN CHECK ===");
                System.out.println("Email from DB: " + userDb);
                System.out.println("Decrypted Password: " + decryptedPassword);
                System.out.println("Admin role from DB: " + adminRoleFromDB);
                System.out.println("isAdmin parameter from form: " + isAdmin);
                System.out.println("============================");
                
                // Check if email and password match
                if (decryptedPassword != null && userDb.equals(email) && decryptedPassword.equals(password)) {
                    
                    // Check if user is trying to login as admin
                    if (isAdmin != null && isAdmin.equals("1")) {
                        // User wants to login as admin - check if they actually ARE an admin
                        if (adminRoleFromDB != null && adminRoleFromDB.equals("1")) {
                            System.out.println("LOGIN SUCCESS: Admin login");
                            return 2; // Admin login successful
                        } else {
                            System.out.println("LOGIN FAILED: Not an admin but tried admin login");
                            return 0; // Not an admin, deny login
                        }
                    } else {
                        // Regular user login
                        // Check if this user is actually an admin trying to use regular login
                        if (adminRoleFromDB != null && adminRoleFromDB.equals("1")) {
                            System.out.println("LOGIN FAILED: Admin trying to use regular user login");
                            return 0; // Admin must use admin login
                        } else {
                            System.out.println("LOGIN SUCCESS: Regular user login");
                            return 1; // Regular user login successful
                        }
                    }
                } else {
                    System.out.println("LOGIN FAILED: Password mismatch");
                    return 0; // Password mismatch
                }
            } else {
                System.out.println("LOGIN FAILED: Email not found");
                return 0; // No matching record found
            }
        } catch (SQLException | ClassNotFoundException ex) {
            System.out.println("LOGIN ERROR: Database exception");
            ex.printStackTrace();
            return -1;
        } catch (Exception e) {
            System.out.println("LOGIN ERROR: General exception");
            e.printStackTrace();
            return -1;
        }
    }


    // addProduct (No changes needed)
    public int addProduct(ProductsModel productModel) {
        try (Connection con = getConnection();
                PreparedStatement product = con.prepareStatement(ProductStringUtils.INSERT_PRODUCT);
                PreparedStatement checkProduct = con.prepareStatement(ProductStringUtils.GET_PRODUCT_NAME)) {

            checkProduct.setString(1, productModel.getProductName());
            try (ResultSet checkProductRs = checkProduct.executeQuery()) {
                if (checkProductRs.next()) {
                    return -2; // Product already exists
                }
            }

            product.setString(1, productModel.getProductName());
            product.setString(2, productModel.getProductDescription());
            product.setString(3, productModel.getProductCategory());
            product.setInt(4, productModel.getProductPrice());
            product.setInt(5, productModel.getProductStock());
            product.setString(6, productModel.getProductModels());
            product.setString(7, productModel.getProductSize());
            product.setString(8, productModel.getProductColor());
            product.setString(9, productModel.getProductDialShape());
            product.setString(10, productModel.getProductCompatibleOs());
            product.setString(11, productModel.getImageUrlFromPart());

            int result = product.executeUpdate();
            return result > 0 ? 1 : 0;

        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
            return -1; 
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    // getUserDetails (No changes needed)
    public UsersModel getUserDetails(String email) throws ClassNotFoundException {
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement(StringUtils.GET_LOGIN_INFO)) {
            statement.setString(1, email);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    UsersModel user = new UsersModel();
                    user.setUserName(resultSet.getString("userName"));
                    user.setEmail(resultSet.getString("email"));
                    user.setPhone(resultSet.getString("phone"));
                    user.setLocation(resultSet.getString("location"));
                    return user;
                } else {
                    return null;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace(); 
            return null;
        }
    }

    // get users
    public List<UsersModel> getAllUsers1(String email) {
        List<UsersModel> users = new ArrayList<>();
        try (Connection con = getConnection()) {
            PreparedStatement st = con.prepareStatement("SELECT * FROM users WHERE email=?");
            st.setString(1, email);

            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                UsersModel user = new UsersModel();
                
                // --- FIX 4: Changed "user_id" to "id" to fix the SQLException ---
                // If your column name is still 'user_id', change this back.
                // But this was the cause of your stack trace error.
                user.setUserId(rs.getInt("id")); 
                
                user.setUserName(rs.getString("userName"));
                user.setPhone(rs.getString("phone"));
                user.setEmail(rs.getString("email"));
                user.setLocation(rs.getString("location"));
                user.setImageUrlFromString(rs.getString("profile_Img"));
                users.add(user);
            }
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
        }
        return users;
    }

    // get user_id
    public UsersModel getUserId(String email) throws ClassNotFoundException {
        // --- FIX 4: Changed "user_id" to "id" ---
        try (Connection connection = getConnection();
                PreparedStatement statement = connection.prepareStatement("SELECT id FROM users WHERE email=?")) {
            statement.setString(1, email);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    UsersModel user = new UsersModel();
                    user.setUserId(resultSet.getInt("id"));
                    return user;
                } else {
                    return null;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace(); 
            return null;
        }
    }
    
    // list all users (No changes needed)
    public List<UsersModel> getAllUsers() {
        List<UsersModel> users = new ArrayList<>();
        try (Connection con = getConnection()) {
            PreparedStatement st = con.prepareStatement(StringUtils.GET_ALL_USERS);
            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                UsersModel user = new UsersModel();
                user.setEmail(rs.getString("email"));
                user.setLocation(rs.getString("location"));
                user.setImageUrlFromString(rs.getString("profile_Img"));
                users.add(user);
            }
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
        }
        return users;
    }
    
    // list all Contacts (No changes needed)
    public List<AboutUsModel> getAllContacts() {
        List<AboutUsModel> contacts = new ArrayList<>();
        try (Connection con = getConnection()) {
            PreparedStatement st = con.prepareStatement(StringUtils.GET_ALL_CONTACT);
            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                AboutUsModel contact = new AboutUsModel();
                contact.setUserEmail(rs.getString("user_email"));
                contact.setUserPhone(rs.getString("user_phone"));
                contact.setMessage(rs.getString("message"));
                contacts.add(contact);
            }
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
        }
        return contacts;
    }

    // list all products (No changes needed)
    public List<ProductsModel> getAllProducts() {
        List<ProductsModel> products = new ArrayList<>();
        try (Connection con = getConnection()) {
            PreparedStatement st = con.prepareStatement(ProductStringUtils.GET_ALL_PRODUCTS);
            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                ProductsModel product = new ProductsModel();
                product.setProdId(rs.getInt("prod_Id"));
                product.setProductName(rs.getString("prod_Name"));
                product.setProductDescription(rs.getString("prod_Description"));
                product.setProductCategory(rs.getString("prod_Category"));
                product.setProductPrice(rs.getInt("prod_price"));
                product.setProductStock(rs.getInt("prod_Stock"));
                product.setProductModels(rs.getString("prod_model"));
                product.setProductSize(rs.getString("prod_size"));
                product.setProductColor(rs.getString("prod_color"));
                product.setProductDialShape(rs.getString("prod_dial_shape"));
                product.setProductCompatibleOs(rs.getString("prod_compatible_os"));
                product.setImageUrlFromString(rs.getString("profile_Img"));
                products.add(product);
            }
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
        }
        return products;
    }
    
    // delete product (No changes needed)
    public int deleteProduct(int id) {
        try (Connection con = getConnection()) {
            PreparedStatement deleteFromOrders = con.prepareStatement("DELETE FROM orders WHERE cart_id IN (SELECT cart_id FROM carts WHERE prod_id = ?)");
            deleteFromOrders.setInt(1, id);
            deleteFromOrders.executeUpdate();
            
            PreparedStatement deleteFromCarts = con.prepareStatement("DELETE FROM carts WHERE prod_id = ?");
            deleteFromCarts.setInt(1, id);
            deleteFromCarts.executeUpdate();
            
            PreparedStatement deleteProductStmt = con.prepareStatement("DELETE FROM products WHERE prod_id = ?");
            deleteProductStmt.setInt(1, id);
            int result = deleteProductStmt.executeUpdate();
            
            return result > 0 ? 1 : 0; 
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
            return -1; 
        }
    }

    // delete cart (No changes needed)
    public int deleteCart(String cartId) {
        try (Connection con = getConnection()) {
            PreparedStatement st = con.prepareStatement(ProductStringUtils.DELETE_CART_INFO_BY_ID);
            st.setString(1, cartId);

            int result = st.executeUpdate();
            return result > 0 ? 1 : 0; 
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
            return -1; 
        }
    }

    // update product (No changes needed)
    public int updateProduct(ProductsModel productModel) {
        try (Connection con = getConnection()) {
            PreparedStatement st = con.prepareStatement(ProductStringUtils.UPDATE_PRODUCT_WITH_IMAGE);

            st.setString(1, productModel.getProductName());
            st.setString(2, productModel.getProductDescription());
            st.setString(3, productModel.getProductCategory());
            st.setInt(4, productModel.getProductPrice());
            st.setInt(5, productModel.getProductStock());
            st.setString(6, productModel.getProductModels());
            st.setString(7, productModel.getProductSize());
            st.setString(8, productModel.getProductColor());
            st.setString(9, productModel.getProductDialShape());
            st.setString(10, productModel.getProductCompatibleOs());
            st.setString(11, productModel.getImageUrlFromPart());
            st.setInt(12, productModel.getProdId());

            int result = st.executeUpdate();
            return result > 0 ? 1 : 0;
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
            return -1;
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }
    
    // update user (No changes needed)
    public int updateUser(UsersModel userModel) {
        try (Connection con = getConnection()) {
            PreparedStatement st = con.prepareStatement(ProductStringUtils.UPDATE_USER_WITH_IMAGE);

            st.setString(1, userModel.getUserName());
            st.setString(2, userModel.getEmail());
            st.setString(3, userModel.getLocation());
            st.setString(4, userModel.getPhone());
            st.setString(5, userModel.getImageUrlFromPart());
            st.setInt(6, userModel.getUserId());

            int result = st.executeUpdate();
            return result > 0 ? 1 : 0;
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
            return -1;
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    // add to cart (No changes needed)
    public int addCart(CartModel cartModel) {
        try (Connection con = getConnection();
                PreparedStatement product = con.prepareStatement(StringUtils.ADD_TO_CART)) {
            product.setInt(1, cartModel.getQuantity());
            product.setString(2, cartModel.getProductId());
            product.setString(3, cartModel.getUserId());
            int result = product.executeUpdate();
            return result > 0 ? 1 : 0;
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
            return -1; 
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    // display cart (No changes needed)
    public List<CartModel> displayCart(String userId) {
        List<CartModel> carts = new ArrayList<>();
        try (Connection con = getConnection()) {
            PreparedStatement st = con.prepareStatement(StringUtils.CART_DISPLAY);
            st.setString(1, userId);

            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                CartModel cart = new CartModel();
                cart.setCartId(rs.getInt("cart_id"));
                cart.setQuantity(rs.getInt("quantity"));
                cart.setPrice(rs.getString("prod_price"));
                cart.setName(rs.getString("prod_name"));
                cart.setCartStatus(rs.getInt("cart_status"));
                cart.setImage(rs.getString("profile_Img"));
                carts.add(cart);
            }
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
        }
        return carts;
    }
    
    public String getUserIdByEmail(String email) {
        String userid = null;
        // --- FIX 4: Changed "user_id" to "id" ---
        try (Connection con = getConnection();
                PreparedStatement stmt = con.prepareStatement("SELECT id FROM users WHERE email = ?")) {

            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    userid = rs.getString("id");
                }
            }
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
        }
        return userid;
    }

    // add to Order (No changes needed)
    public int addOrder(OrderModel orderModel) {
        try (Connection con = getConnection();
                PreparedStatement product = con.prepareStatement("INSERT INTO orders (cart_id) VALUES (?)")) {
            product.setString(1, orderModel.getCartId());
            int result = product.executeUpdate();
            return result > 0 ? 1 : 0;
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
            return -1; 
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }
    
    // setorderStatus (No changes needed)
    public void setOrderStatus(int cartStatus, String cardId) {
        try (Connection con = getConnection();
                PreparedStatement ps = con.prepareStatement("UPDATE carts SET cart_status = ? WHERE cart_id = ?")) {
            ps.setInt(1, cartStatus);
            ps.setString(2, cardId);
            ps.executeUpdate();
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace();
        }
    }

    // set order status 1 for order (No changes needed)
    public void setOrderStatus1(int orderStatus, String orderId) {
        try (Connection con = getConnection();
                PreparedStatement ps = con.prepareStatement("UPDATE orders SET order_status = ? WHERE order_id = ?")) {
            ps.setInt(1, orderStatus);
            ps.setString(2, orderId);
            ps.executeUpdate();
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace();
        }
    }

    // display order (No changes needed)
    public List<OrderModel> displayOrder(String userId) {
        List<OrderModel> orders = new ArrayList<>();
        try (Connection con = getConnection()) {
            PreparedStatement st = con.prepareStatement(StringUtils.ORDER_DISPLAY);
            st.setString(1, userId);
            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                OrderModel order = new OrderModel();
                order.setQuantity(rs.getInt("quantity"));
                order.setPrice(rs.getInt("prod_price"));
                order.setName(rs.getString("prod_name"));
                order.setImage(rs.getString("profile_Img"));
                orders.add(order);
            }
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
        }
        return orders;
    }
    
    // Display admin Order (No changes needed)
    public List<OrderModel> displayAdminOrder() {
        List<OrderModel> orders = new ArrayList<>();
        try (Connection con = getConnection()) {
            PreparedStatement st = con.prepareStatement(StringUtils.ADMIN_ORDER_DISPLAY);
            ResultSet rs = st.executeQuery();
            while (rs.next()) {
                OrderModel order = new OrderModel();
                order.setQuantity(rs.getInt("quantity"));
                order.setPrice(rs.getInt("prod_price"));
                order.setName(rs.getString("prod_name"));
                order.setOrderId(rs.getInt("order_id"));
                order.setOrderStatus(rs.getInt("order_status"));
                order.setCartStatus(rs.getInt("cart_status"));
                order.setImage(rs.getString("profile_Img"));
                order.setUserName(rs.getString("userName"));
                order.setEmail(rs.getString("email"));
                orders.add(order);
            }
        } catch (SQLException | ClassNotFoundException ex) {
            ex.printStackTrace(); 
        }
        return orders;
    }
    
    // Search functionality (No changes needed)
    public List<ProductsModel> searchProducts(String query) throws Exception {
        List<ProductsModel> products = new ArrayList<>();
        DatabaseController dbController = new DatabaseController();
        try (Connection con = dbController.getConnection()) {
            PreparedStatement ps = con.prepareStatement("SELECT * FROM products WHERE prod_name LIKE ? OR prod_price LIKE ?");
            ps.setString(1, "%" + query + "%");
            ps.setString(2, "%" + query + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ProductsModel product = new ProductsModel();
                    product.setProdId(rs.getInt("prod_id"));
                    product.setProductName(rs.getString("prod_name"));
                    product.setProductDescription(rs.getString("prod_description"));
                    product.setProductPrice(rs.getInt("prod_price"));
                    product.setImageUrlFromString(rs.getString("profile_Img"));
                    products.add(product);
                }
            }
        }
        return products;
    }
}