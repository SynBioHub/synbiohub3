from unittest import TestCase
from test_functions import compare_post_request
from test_user import assert_login_status_match
from test_arguments import test_print


class TestBeforeLogin(TestCase):

    def test_before_login(self):
        headers = {"Accept": "text/plain"}

        # test_post_bad_login(self):
        test_print("test_post_bad_login starting")
        bad_login_info = {'email' : 'bademail',
                          'password' : 'test'}
        assert_login_status_match(bad_login_info, headers=headers)
        test_print("test_post_bad_login completed")

        # test_no_username_login(self):
        test_print("test_no_username_login starting")
        no_email_info = {'password' : 'test'}
        compare_post_request("/login", no_email_info, test_name='no_email_login', headers=headers)
        test_print("test_no_username_login completed")

        # test_no_password_login(self):
        test_print("test_no_password_login starting")
        no_password_info = {'email' : 'test@user.synbiohub'}
        compare_post_request("/login", no_password_info, test_name='no_password_login', headers=headers)
        test_print("test_no_password_login completed")
