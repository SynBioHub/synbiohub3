from unittest import TestCase
from test_arguments import test_print, SETUP_URI_PREFIX
from test_functions import compare_get_request, compare_post_request, login_with

PRIVATE_COLLECTION_2_URI = f"{SETUP_URI_PREFIX}user/testuser/testid2/testid2_collection/1"
PUBLIC_PART_URI = f"{SETUP_URI_PREFIX}public/igem/BBa_B0034/1"


class TestCollections(TestCase):

    def test_collections(self):
        test_type = "Collection"
        login_with({'email': 'test@user.synbiohub', 'password': 'test'}, 1)

        # test_addToCollection (public part -> private collection)
        test_print("test_addToCollection_public starting")
        compare_post_request(
            "/public/:collectionId/:displayId/:version/addToCollection",
            data={'collections': PRIVATE_COLLECTION_2_URI},
            headers={"Accept": "text/plain"},
            route_parameters=["igem", "BBa_B0034", "1"],
            test_name="add_public_part_to_private_collection",
            test_type=test_type,
        )
        test_print("test_addToCollection_public completed")

        # test_addToCollection (private part -> another private collection)
        test_print("test_addToCollection_private starting")
        compare_post_request(
            "/user/:userId/:collectionId/:displayId/:version/addToCollection",
            data={'collections': PRIVATE_COLLECTION_2_URI},
            headers={"Accept": "text/plain"},
            route_parameters=["testuser", "testid1", "BBa_I0462", "1"],
            test_name="add_private_part_to_private_collection",
            test_type=test_type,
        )
        test_print("test_addToCollection_private completed")

        # test_removeMembership (unlink public part from private collection)
        test_print("test_removeMembership starting")
        compare_post_request(
            "/user/:userId/:collectionId/:displayId/:version/removeMembership",
            data={'member': PUBLIC_PART_URI},
            headers={"Accept": "text/plain"},
            route_parameters=["testuser", "testid2", "testid2_collection", "1"],
            test_name="remove_public_part_membership",
            test_type=test_type,
        )
        test_print("test_removeMembership completed")

        # test_remove (delete private part owned in testid1 and its references)
        test_print("test_remove starting")
        compare_get_request(
            "/user/:userId/:collectionId/:displayId/:version/remove",
            route_parameters=["testuser", "testid1", "BBa_I0462", "1"],
            headers={"Accept": "text/plain"},
            test_name="remove_private_part",
            test_type=test_type,
        )
        test_print("test_remove completed")
